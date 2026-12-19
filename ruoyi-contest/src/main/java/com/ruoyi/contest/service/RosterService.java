package com.ruoyi.contest.service;

import java.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.alibaba.fastjson2.JSON;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.contest.domain.ContestConfirm;
import com.ruoyi.contest.mapper.*;
import com.ruoyi.contest.review.ReviewPlanService;
import com.ruoyi.system.service.ISysUserService;
import static com.ruoyi.contest.tenant.SchoolContext.*;

@Service
public class RosterService {
    @Autowired JdbcTemplate db;
    @Autowired TeamService teams;
    @Autowired ContestService contest;
    @Autowired RegistrationMapper reg;
    @Autowired ContestConfirmMapper confirms;
    @Autowired ISysUserService users;
    @Autowired ReviewPlanService plans;

    public static class Policy {
        public boolean invitation, review, importEdit, advisorRequired, sameCollege, existingOnly, freezeAfterSubmit;
        public int advisorMax=2;
    }
    public static class Person {
        public Long userId;
        public String realName="", studentNo="", college="", phone="", email="", className="", userName="";
    }
    public static class Advisor {
        public String name="", unit="", phone="";
    }
    public static class Form {
        public Long teamId;
        public int version;
        public String teamName="", track="", intro="", college="";
        public List<Person> members=new ArrayList<>();
        public List<Advisor> advisors=new ArrayList<>();
    }
    private static final String SCOPE=" where school_id=? and contest_id=?";
    private static void check(boolean ok,String message) {
        if (!ok) throw new ServiceException(message);
    }
    public Policy policy() {
        String json=db.queryForObject("select roster_policy from biz_contest_event"+SCOPE,String.class,getSchoolId(),getContestId());
        return json==null ? new Policy() : JSON.parseObject(json,Policy.class);
    }
    @Transactional
    public void configure(TeamService.Rules rules,Policy p) {
        check(p!=null && p.advisorMax>=1 && p.advisorMax<=10,"指导老师上限为 1 至 10 人");
        teams.configure(rules);
        db.update("update biz_contest_event set roster_policy=?"+SCOPE,JSON.toJSONString(p),getSchoolId(),getContestId());
    }
    private Form current(ContestConfirm c) {
        Form f=db.queryForObject("select details,roster_version from biz_team"+SCOPE+" and team_id=?",(r,i)->{
            Form value=r.getString(1)==null ? new Form() : JSON.parseObject(r.getString(1),Form.class);
            value.version=r.getInt(2);
            return value;
        },getSchoolId(),getContestId(),c.teamId);
        f.teamId=c.teamId;
        f.teamName=c.teamName;
        f.members=db.query("select c.*,u.user_name from biz_contest_confirm c join sys_user u using(user_id) where c.school_id=? and c.contest_id=? and c.team_id=? and c.confirm_status='0' order by c.user_id=? desc,c.confirm_id",(r,i)->{
            Person m=new Person();
            m.userId=r.getLong("user_id");
            m.realName=r.getString("real_name");
            if (c.userId.equals(c.leaderId) || c.userId.equals(m.userId)) {
                m.studentNo=r.getString("student_no"); m.college=r.getString("college");
                m.phone=r.getString("phone"); m.email=r.getString("email");
                m.className=r.getString("class_name"); m.userName=r.getString("user_name");
            }
            return m;
        },getSchoolId(),getContestId(),c.teamId,c.leaderId);
        if (!c.userId.equals(c.leaderId)) f.advisors.forEach(a->a.phone="");
        return f;
    }
    private static final String LIVE=" and state in ('draft','pending','returned')";
    private List<Map<String,Object>> requests(Long uid) {
        var rows=db.queryForList("select id,content,state,note,team_id from biz_roster_request"+SCOPE+" and owner_id=?"+LIVE+" order by id desc limit 1",getSchoolId(),getContestId(),uid);
        rows.forEach(r->r.put("form",JSON.parseObject((String)r.remove("content"),Form.class)));
        return rows;
    }
    public Map<String,Object> mine() {
        Long uid=SecurityUtils.getUserId();
        var c=confirms.selectByUserId(uid);
        Map<String,Object> result=new HashMap<>();
        result.put("policy",policy());
        result.put("inPeriod",contest.stageActive("register"));
        if (c!=null && "0".equals(c.confirmStatus)) result.put("form",current(c));
        if (c==null || ("0".equals(c.confirmStatus) && uid.equals(c.leaderId))) {
            var list=requests(uid);
            if (!list.isEmpty() && Objects.equals(list.get(0).get("team_id"),c==null?null:c.teamId))
                result.put("application",list.get(0));
        }
        return result;
    }
    private void lockOwner(Long uid) {
        db.queryForObject("select user_id from sys_user where user_id=? and status='0' and del_flag='0' for update",Long.class,uid);
    }
    private static String clean(String s,int size) {
        String v=s==null ? "" : s.strip();
        check(v.length()<=size,"报名资料字段过长，请检查输入");
        return v;
    }
    static void validate(Form f,Policy p,TeamService.Rules rules) {
        f.teamName=clean(f.teamName,80);
        f.college=clean(f.college,128);
        f.track=clean(f.track,32);
        f.intro=clean(f.intro,500);
        check(!f.teamName.isEmpty(),"请填写队伍名称");
        check(f.members.size()>=rules.min() && f.members.size()<=rules.max(),"队伍人数不符合赛事要求");
        check(f.advisors.size()<=p.advisorMax && (!p.advisorRequired || !f.advisors.isEmpty()),"请核对指导老师人数");
        for (Advisor a:f.advisors) {
            check(a!=null,"请填写指导老师");
            a.name=clean(a.name,64); a.unit=clean(a.unit,128); a.phone=clean(a.phone,20);
            check(!a.name.isEmpty(),"请填写指导老师姓名");
        }
        Set<String> numbers=new HashSet<>(),accounts=new HashSet<>();
        Set<Long> ids=new HashSet<>();
        for (Person m:f.members) {
            check(m!=null,"请核对成员信息");
            m.realName=clean(m.realName,64); m.studentNo=clean(m.studentNo,32);
            m.phone=clean(m.phone,20); m.college=clean(m.college,128);
            m.className=clean(m.className,100); m.email=clean(m.email,128); m.userName=clean(m.userName,30);
            check(!m.realName.isEmpty() && !m.studentNo.isEmpty(),"请填写每个人的姓名和学号");
            check(numbers.add(m.studentNo.toLowerCase(Locale.ROOT)) && (m.userId==null || ids.add(m.userId))
                && (m.userName.isEmpty() || accounts.add(m.userName.toLowerCase(Locale.ROOT))),"队内学号或账号重复");
            check(!p.sameCollege || (!f.college.isEmpty() && f.college.equals(m.college)),"本场要求全员与队伍所属学院一致");
        }
    }
    @Transactional
    public String save(Form f,boolean draft) {
        Long uid=SecurityUtils.getUserId();
        check(SecurityUtils.getLoginUser().getUser().getRoles().stream().anyMatch(r->"team".equals(r.getRoleKey())),"请使用学生账号报名");
        lockOwner(uid);
        check(requests(uid).stream().noneMatch(r->"pending".equals(r.get("state"))),"请先撤回待审核申请");
        return process(uid,f,draft,false);
    }
    private String process(Long uid,Form f,boolean draft,boolean approved) {
        check(f!=null && f.members!=null && !f.members.isEmpty() && f.members.size()<=50 && f.advisors!=null && f.advisors.size()<=10 && JSON.toJSONString(f).length()<120000,"请核对报名表");
        String mode=reg.mode(getSchoolId(),getContestId());
        Policy p=policy();
        boolean open=contest.stageActive("register");
        var c=confirms.selectByUserId(uid);
        Map<Long,Person> old=new LinkedHashMap<>();
        boolean imported=false, review=p.review;
        if (f.teamId==null) {
            check(c==null && !p.invitation && !"import".equals(mode) && (open || approved),"当前不能新建报名，请检查报名时间、方式及已有队伍");
            check(f.members.get(0)!=null && (f.members.get(0).userId==null || uid.equals(f.members.get(0).userId)),"首行必须是本人");
            f.members.get(0).userId=uid;
        } else {
            check(c!=null && "0".equals(c.confirmStatus) && f.teamId.equals(c.teamId) && uid.equals(teams.lock(f.teamId)),"仅当前队长可编辑本队");
            imported="import".equals(c.source);
            check(imported ? p.importEdit : !p.invitation && !"import".equals(mode),"该队伍由管理员维护或使用邀请模式");
            teams.requireMutable(f.teamId);
            Form before=current(c);
            check(before.version==f.version,"队伍已更新，请重新载入后再修改");
            check(f.members.get(0)!=null && uid.equals(f.members.get(0).userId),"请通过转让队长操作更换负责人");
            check(db.queryForObject("select count(*) from biz_team_invite where team_id=?",Integer.class,f.teamId)==0,"请先处理待确认邀请");
            before.members.forEach(m->old.put(m.userId,m));
            review|=!open || p.freezeAfterSubmit;
        }
        if (draft) check(f.members.stream().noneMatch(Objects::isNull) && f.advisors.stream().noneMatch(Objects::isNull),"请核对表单");
        if (!draft) {
            validate(f,p,teams.rules());
            check(f.track.isEmpty() || plans.tracks().containsKey(f.track),"请选择有效赛道");
            check(db.queryForObject("select count(*) from biz_team"+SCOPE+" and team_name=? and team_id<>?",Integer.class,getSchoolId(),getContestId(),f.teamName,f.teamId==null?0:f.teamId)==0,"队名已使用");
            for (Person m:f.members) {
                Person prev=old.get(m.userId);
                if (m.userId!=null) {
                    check(prev!=null || (f.teamId==null && m==f.members.get(0)),"成员身份不属于本队");
                    if (prev!=null) {
                        review|=!prev.studentNo.equals(m.studentNo) || !prev.realName.equals(m.realName);
                        m.userName=prev.userName;
                    } else m.userName=users.selectUserById(uid).getUserName();
                } else if (!m.userName.isEmpty()) {
                    review=true;
                } else check(!p.existingOnly,"请填写队员已有的登录账号");
                var same=confirms.selectByStudentNo(m.studentNo);
                check(same==null || same.userId.equals(m.userId),"学号已登记，请核对或联系管理员");
            }
        }
        String state=draft?"draft":review&&!approved?"pending":"accepted";
        db.update("delete from biz_roster_request"+SCOPE+" and owner_id=? and state='draft'",getSchoolId(),getContestId(),uid);
        db.update("update biz_roster_request set state='replaced'"+SCOPE+" and owner_id=?"+LIVE,getSchoolId(),getContestId(),uid);
        if ("accepted".equals(state)) apply(uid,f,old,imported);
        db.update("insert into biz_roster_request(school_id,contest_id,owner_id,team_id,state,content,reviewer) values(?,?,?,?,?,?,?)",
            getSchoolId(),getContestId(),uid,f.teamId,state,JSON.toJSONString(f),approved?SecurityUtils.getUserId():null);
        return state;
    }

    private Long resolve(Person m) {
        Long role=reg.studentRole();
        check(role!=null,"请启用参赛队伍角色");
        if (!m.userName.isEmpty()) {
            SysUser u=users.selectUserByUserName(m.userName);
            check(u!=null && m.userName.equals(u.getUserName()) && reg.accounts(m.userName)==1 && !u.isAdmin() &&
                "0".equals(u.getStatus()) && u.getRoles().size()==1 && role.equals(u.getRoles().get(0).getRoleId()),"请核对已有学生登录账号");
            check(confirms.selectByUserId(u.getUserId())==null,"已有账号已报名或退赛");
            return u.getUserId();
        }
        SysUser u=new SysUser();
        m.userName="s"+UUID.randomUUID().toString().replace("-","").substring(0,16);
        u.setUserName(m.userName);
        u.setNickName(m.realName.substring(0,Math.min(30,m.realName.length())));
        u.setStatus("0");
        u.setCreateBy("team-registration");
        u.setPassword(SecurityUtils.encryptPassword(UUID.randomUUID().toString()));
        u.setRoleIds(new Long[]{role});
        users.insertUser(u);
        db.update("insert into biz_roster_activation(user_id,school_id,contest_id) values(?,?,?)",u.getUserId(),getSchoolId(),getContestId());
        return u.getUserId();
    }
    private void apply(Long uid,Form f,Map<Long,Person> old,boolean imported) {
        if (f.teamId==null) f.teamId=teams.create(f.teamName,uid);
        var details=Map.of("college",f.college,"intro",f.intro,"track",f.track,"advisors",f.advisors);
        db.update("update biz_team set team_name=?,details=?,roster_version=roster_version+1"+SCOPE+" and team_id=?",
            f.teamName,JSON.toJSONString(details),getSchoolId(),getContestId(),f.teamId);
        for (Person m:f.members) {
            if (m.userId==null) m.userId=resolve(m);
            if (old.remove(m.userId)==null) {
                ContestConfirm entry=new ContestConfirm();
                entry.teamId=f.teamId; entry.userId=m.userId; entry.realName=m.realName; entry.studentNo=m.studentNo;
                entry.college=m.college; entry.phone=m.phone; entry.source=imported?"import":"self";
                confirms.insert(entry);
            }
            db.update("update biz_contest_confirm set real_name=?,student_no=?,college=?,phone=?,email=?,class_name=?"+SCOPE+" and team_id=? and user_id=?",
                m.realName,m.studentNo,m.college,m.phone,m.email,m.className,getSchoolId(),getContestId(),f.teamId,m.userId);
        }
        for (Long removed:old.keySet()) {
            db.update("update biz_roster_activation set digest=null,expires=null"+SCOPE+" and user_id=?",getSchoolId(),getContestId(),removed);
            confirms.deleteByUser(removed);
        }
        Person leader=f.members.get(0);
        db.update("update biz_project set leader_name=?,leader_no=?,revision=revision+1"+SCOPE+" and team_id=? and status in ('draft','rejected')",
            leader.realName,leader.studentNo,getSchoolId(),getContestId(),f.teamId);
    }
    public List<Map<String,Object>> history() {
        var rows=db.queryForList("select id,team_id as teamId,state,content,note,updated,reviewer,owner_id as ownerId from biz_roster_request"+SCOPE+
            " and state in ('accepted','returned','pending') order by state='pending' desc,id desc",getSchoolId(),getContestId());
        rows.forEach(r->r.put("form",JSON.parseObject((String)r.remove("content"),Form.class)));
        return rows;
    }
    public void withdraw() {
        check(db.update("update biz_roster_request set state='draft'"+SCOPE+" and owner_id=? and state='pending'",getSchoolId(),getContestId(),SecurityUtils.getUserId())==1,"申请已处理");
    }
    @Transactional
    public void decide(Long id,boolean accept,String note) {
        var rows=db.queryForList("select owner_id,content from biz_roster_request"+SCOPE+" and id=? and state='pending' for update",getSchoolId(),getContestId(),id);
        check(!rows.isEmpty(),"申请不存在或已处理");
        var row=rows.get(0);
        Long uid=((Number)row.get("owner_id")).longValue();
        if (accept) {
            lockOwner(uid);
            check(db.queryForObject("select count(*) from sys_user_role ur join sys_role r using(role_id) where ur.user_id=? and r.role_key='team' and r.status='0' and r.del_flag='0'",Integer.class,uid)>0,"申请人已不是参赛学生");
            process(uid,JSON.parseObject((String)row.get("content"),Form.class),false,true);
        } else {
            check(note!=null && !note.isBlank(),"请填写退回理由");
            db.update("update biz_roster_request set state='returned',reviewer=?,note=? where id=?",SecurityUtils.getUserId(),clean(note,255),id);
        }
    }
    public String issue(Long uid) {
        String key=UUID.randomUUID().toString().replace("-","");
        check(db.update("update biz_roster_activation a join biz_contest_confirm c using(school_id,contest_id,user_id) join sys_user u using(user_id) set a.digest=sha2(?,256),a.expires=date_add(now(),interval 24 hour) where a.school_id=? and a.contest_id=? and a.user_id=? and c.confirm_status='0' and u.pwd_update_date is null and u.status='0' and u.del_flag='0' and u.create_by='team-registration'",
            key,getSchoolId(),getContestId(),uid)==1,"仅可为本赛事尚未激活的自动创建账号发码");
        return key;
    }
    @Transactional
    public void activate(String key,String password) {
        check(key!=null && key.matches("[0-9a-f]{32}") && password!=null && password.length()>=10 && password.length()<=20 && !password.isBlank(),"请填写有效激活码和 10 至 20 位密码");
        var ids=db.queryForList("select a.user_id from biz_roster_activation a join biz_contest_confirm c using(school_id,contest_id,user_id) where a.digest=sha2(?,256) and a.expires>now() and c.confirm_status='0' and a.school_id=? and a.contest_id=? for update",Long.class,key,getSchoolId(),getContestId());
        check(ids.size()==1,"激活码无效或已过期");
        check(db.update("update sys_user set password=?,pwd_update_date=now() where user_id=? and pwd_update_date is null and create_by='team-registration' and status='0' and del_flag='0'",
            SecurityUtils.encryptPassword(password),ids.get(0))==1,"账号不可激活");
        db.update("delete from biz_roster_activation where user_id=?",ids.get(0));
    }
}
