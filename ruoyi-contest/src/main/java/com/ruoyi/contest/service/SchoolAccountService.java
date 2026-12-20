package com.ruoyi.contest.service;

import java.security.MessageDigest;
import java.util.HexFormat;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.contest.mapper.RegistrationMapper;
import com.ruoyi.common.core.service.LoginIdentityResolver;
import com.ruoyi.system.service.ISysUserService;
import static com.ruoyi.contest.tenant.SchoolContext.getSchoolId;

/** 学校内学号/工号与全平台唯一登录账号的双向映射。 */
@Service
public class SchoolAccountService implements LoginIdentityResolver {
    @Autowired private JdbcTemplate db;
    @Autowired private ISysUserService users;
    @Autowired private RegistrationMapper registration;
    @Autowired private InitialCredentialService credentials;

    public record Account(SysUser user, boolean created) {}

    @Override
    public String resolve(String username) {
        String input = username == null ? "" : username.strip();
        if (input.isEmpty()) return username;
        var found=db.queryForList("select login_name from biz_school_identity where school_id=? and identity_no=?",String.class,getSchoolId(),normalizeIdentity(input));
        String mapped=found.isEmpty()?null:found.get(0);
        if (mapped != null) return mapped;
        SysUser direct = users.selectUserByUserName(input);
        if (direct != null) {
            Long owner = identitySchool(direct.getUserId());
            if (owner != null && !owner.equals(getSchoolId())) throw new ServiceException("请使用所属学校的赛事入口登录");
            if (owner == null && !direct.isAdmin() && input.length()<=32 && !input.equals(internalName(getSchoolId(),input))) {
                // 历史直接使用学号/工号的账号，在本校首次登录时补映射。
                if (registration.studentRole() != null && direct.getRoles()!=null && direct.getRoles().stream().anyMatch(r->"team".equals(r.getRoleKey())))
                    map(direct.getUserId(),input,direct.getUserName());
            }
            return input;
        }
        String internal = internalName(getSchoolId(),input);
        SysUser legacy = users.selectUserByUserName(internal);
        if (legacy != null) {
            map(legacy.getUserId(),input,legacy.getUserName());
            return internal;
        }
        return input;
    }

    public SysUser findExisting(String input) {
        if (input==null || input.isBlank()) return null;
        String login = resolve(input);
        return login==null ? null : users.selectUserByUserName(login);
    }

    /** 新建随机初始密码账号；若本校该学号/工号已有账号则直接返回且不修改密码。 */
    public Account create(String realName,String studentNo,String college,Long roleId,Long teamId) {
        String identity=normalizeIdentity(studentNo);
        SysUser existing=findExisting(identity);
        if (existing!=null) return new Account(existing,false);
        String login=internalName(getSchoolId(),identity);
        existing=users.selectUserByUserName(login);
        if (existing!=null) {
            map(existing.getUserId(),identity,existing.getUserName());
            return new Account(existing,false);
        }
        String initial=credentials.randomPassword();
        SysUser user=new SysUser();
        user.setUserName(login);
        user.setNickName(realName.substring(0,Math.min(30,realName.length())));
        user.setStatus("0");
        user.setCreateBy("school-id-registration");
        user.setPassword(SecurityUtils.encryptPassword(initial));
        user.setRoleIds(new Long[]{roleId});
        SysRole role=new SysRole();role.setRoleId(roleId);role.setRoleKey("team");
        user.setRoles(java.util.List.of(role));
        users.insertUser(user);
        map(user.getUserId(),identity,login);
        credentials.record(user.getUserId(),teamId,identity,realName,login,college,initial);
        return new Account(user,true);
    }

    private Long identitySchool(Long userId) {
        var schools=db.queryForList("select school_id from biz_school_identity where user_id=? order by school_id",Long.class,userId);
        return schools.isEmpty()?null:schools.get(0);
    }
    private void map(Long userId,String identity,String login) {
        db.update("insert ignore into biz_school_identity(school_id,user_id,identity_no,login_name) values(?,?,?,?)",
            getSchoolId(),userId,normalizeIdentity(identity),login);
    }
    static String normalizeIdentity(String value) {
        String id=value==null?"":value.strip().toUpperCase();
        if (id.length()<2 || id.length()>32) throw new ServiceException("学号/工号须为2至32位");
        return id;
    }
    static String internalName(Long schoolId,String value) {
        String id=normalizeIdentity(value);
        String direct="s"+schoolId+"_"+id;
        if (direct.length()<=20 && direct.matches("[a-zA-Z0-9_.-]+")) return direct;
        String hash;
        try { hash=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(id.getBytes(java.nio.charset.StandardCharsets.UTF_8))); }
        catch (java.security.NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
        String prefix="s"+schoolId+"_";
        return prefix+hash.substring(0,Math.max(8,20-prefix.length()));
    }
}
