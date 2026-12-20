package com.ruoyi.contest.service;

import java.io.ByteArrayOutputStream;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.*;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import static com.ruoyi.contest.tenant.SchoolContext.*;

/** 随机初始密码只加密暂存到导出；导出或改密后清除密文，不能查询历史明文。 */
@Service
public class InitialCredentialService {
    private static final SecureRandom RANDOM=new SecureRandom();
    private static final String CHARS="ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";
    private final JdbcTemplate db;
    private final byte[] key;

    @Autowired
    public InitialCredentialService(JdbcTemplate db,@Value("${token.secret:}") String configuredSecret) {
        this.db=db;
        String secret=Optional.ofNullable(System.getenv("CREDENTIAL_ENCRYPTION_KEY")).filter(s->!s.isBlank())
            .orElseGet(()->Optional.ofNullable(System.getenv("TOKEN_SECRET")).filter(s->!s.isBlank()).orElse(configuredSecret));
        if (secret==null || secret.isBlank()) throw new IllegalStateException("缺少初始密码加密密钥");
        try { this.key=MessageDigest.getInstance("SHA-256").digest(secret.getBytes(java.nio.charset.StandardCharsets.UTF_8)); }
        catch (Exception e) { throw new IllegalStateException(e); }
    }

    public String randomPassword() {
        StringBuilder value=new StringBuilder("Aa1@");
        for (int i=0;i<10;i++) value.append(CHARS.charAt(RANDOM.nextInt(CHARS.length())));
        return value.toString();
    }

    public void record(Long userId,Long teamId,String identity,String realName,String login,String college,String password) {
        String batch=UUID.randomUUID().toString().replace("-","");
        db.update("insert into biz_initial_credential(school_id,contest_id,team_id,user_id,batch_no,identity_no,real_name,login_name,college,password_cipher) values(?,?,?,?,?,?,?,?,?,?) " +
            "on duplicate key update team_id=values(team_id),batch_no=values(batch_no),real_name=values(real_name),login_name=values(login_name),college=values(college),password_cipher=values(password_cipher),export_time=null",
            getSchoolId(),getContestId(),teamId,userId,batch,identity,realName,login,college,encrypt(password));
    }

    public void assignTeam(Long userId,Long teamId) {
        db.update("update biz_initial_credential set team_id=? where school_id=? and contest_id=? and user_id=?",teamId,getSchoolId(),getContestId(),userId);
    }

    public int pendingCount() {
        Integer n=db.queryForObject("select count(*) from biz_initial_credential c join sys_user u using(user_id) join biz_contest_confirm m using(school_id,contest_id,user_id) " +
            "where c.school_id=? and c.contest_id=? and c.password_cipher is not null and u.pwd_update_date is null and u.status='0' and u.del_flag='0' and m.confirm_status='0'",
            Integer.class,getSchoolId(),getContestId());
        return n==null?0:n;
    }

    /** 重新生成只影响尚未改密的账号，旧初始密码立即失效，需重新导出。 */
    @Transactional
    public void regenerate(Long userId) {
        var rows=db.queryForList("select c.* from biz_initial_credential c join sys_user u using(user_id) join biz_contest_confirm m using(school_id,contest_id,user_id) " +
            "where c.school_id=? and c.contest_id=? and c.user_id=? and u.pwd_update_date is null and u.status='0' and u.del_flag='0' and m.confirm_status='0' for update",
            getSchoolId(),getContestId(),userId);
        if (rows.size()!=1) throw new ServiceException("仅可为当前赛事尚未激活的新建账号重新生成");
        var row=rows.get(0);
        String password=randomPassword();
        db.update("update sys_user set password=? where user_id=? and pwd_update_date is null",SecurityUtils.encryptPassword(password),userId);
        record(userId,row.get("team_id")==null?null:((Number)row.get("team_id")).longValue(),(String)row.get("identity_no"),
            (String)row.get("real_name"),(String)row.get("login_name"),(String)row.get("college"),password);
    }

    @Transactional
    public ExportFile export() {
        var rows=db.queryForList("select c.*,t.team_name from biz_initial_credential c join sys_user u using(user_id) join biz_contest_confirm m using(school_id,contest_id,user_id) " +
            "left join biz_team t on t.school_id=c.school_id and t.contest_id=c.contest_id and t.team_id=c.team_id " +
            "where c.school_id=? and c.contest_id=? and c.password_cipher is not null and u.pwd_update_date is null and u.status='0' and u.del_flag='0' and m.confirm_status='0' order by c.credential_id",
            getSchoolId(),getContestId());
        if (rows.isEmpty()) throw new ServiceException("没有可导出的新建未激活账号");
        try (XSSFWorkbook workbook=new XSSFWorkbook(); ByteArrayOutputStream out=new ByteArrayOutputStream()) {
            var sheet=workbook.createSheet("初始账号密码");
            String[] heads={"学校编码","赛事编码","团队名称","姓名","学号/工号","登录账号","随机初始密码","学院","生成批次"};
            Row header=sheet.createRow(0);
            for (int i=0;i<heads.length;i++) header.createCell(i).setCellValue(heads[i]);
            int line=1;
            for (var row:rows) {
                Row target=sheet.createRow(line++);
                String[] values={getSchoolCode(),getContestCode(),Objects.toString(row.get("team_name"),""),(String)row.get("real_name"),
                    (String)row.get("identity_no"),(String)row.get("login_name"),decrypt((String)row.get("password_cipher")),
                    Objects.toString(row.get("college"),""),(String)row.get("batch_no")};
                for (int i=0;i<values.length;i++) target.createCell(i).setCellValue(values[i]);
            }
            int[] widths={14,14,24,16,20,24,24,20,34};
            for (int i=0;i<widths.length;i++) sheet.setColumnWidth(i,widths[i]*256);
            workbook.write(out);
            for (var row:rows) db.update("update biz_initial_credential set password_cipher=null,export_time=now() where credential_id=? and password_cipher is not null",row.get("credential_id"));
            return new ExportFile(out.toByteArray(),rows.size());
        } catch (java.io.IOException e) { throw new ServiceException("导出文件生成失败"); }
    }

    public void markActivated(Long userId) {
        db.update("update biz_initial_credential set password_cipher=null where user_id=?",userId);
    }

    String encrypt(String value) {
        try {
            byte[] iv=new byte[12];RANDOM.nextBytes(iv);
            Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,iv));
            byte[] encrypted=cipher.doFinal(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            byte[] result=Arrays.copyOf(iv,iv.length+encrypted.length);
            System.arraycopy(encrypted,0,result,iv.length,encrypted.length);
            return Base64.getEncoder().encodeToString(result);
        } catch (GeneralSecurityException e) { throw new IllegalStateException("初始密码加密失败",e); }
    }

    String decrypt(String value) {
        try {
            byte[] data=Base64.getDecoder().decode(value);
            Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,Arrays.copyOf(data,12)));
            return new String(cipher.doFinal(Arrays.copyOfRange(data,12,data.length)),java.nio.charset.StandardCharsets.UTF_8);
        } catch (GeneralSecurityException e) { throw new ServiceException("初始密码无法解密，请重新生成"); }
    }

    public record ExportFile(byte[] content,int count) {}
}
