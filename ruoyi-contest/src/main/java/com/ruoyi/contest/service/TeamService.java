package com.ruoyi.contest.service;

import java.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.contest.domain.ContestConfirm;
import com.ruoyi.contest.mapper.ContestConfirmMapper;
import static com.ruoyi.contest.tenant.SchoolContext.*;

@Service
public class TeamService {
    @Autowired private JdbcTemplate db;
    @Autowired private ContestConfirmMapper confirms;
    private static final String SCOPE = " where school_id=? and contest_id=? and team_id=?";
    private static final String ACTIVE = " and confirm_status='0'";
    public record Rules(int min, int max, int works, int edit) {}

    public Rules rules() {
        return db.queryForObject("select team_min,team_max,work_max,member_edit from biz_contest_event where school_id=? and contest_id=?",
            (r,n) -> new Rules(r.getInt(1),r.getInt(2),r.getInt(3),r.getInt(4)),getSchoolId(),getContestId());
    }

    public void configure(Rules r) {
        if (r.min<1 || r.max<r.min || r.max>50 || r.works<1 || r.works>50 || (r.edit!=0 && r.edit!=1))
            throw new ServiceException("人数和作品限额应在1到50之间，人数上限不能低于下限");
        db.update("update biz_contest_event set team_min=?,team_max=?,work_max=?,member_edit=? where school_id=? and contest_id=?",
            r.min,r.max,r.works,r.edit,getSchoolId(),getContestId());
    }

    private String name(String value) {
        if (value==null || value.isBlank() || value.strip().length()>80) throw new ServiceException("请填写团队名称，最多80字");
        return value.strip();
    }

    public Long create(String title, Long leader) {
        String value=name(title);
        try {
            db.update("insert into biz_team(school_id,contest_id,team_name,leader_id) values(?,?,?,?)",getSchoolId(),getContestId(),value,leader);
        } catch (DuplicateKeyException e) { throw new ServiceException("本赛事已有同名团队"); }
        return db.queryForObject("select team_id from biz_team where school_id=? and contest_id=? and team_name=?",Long.class,getSchoolId(),getContestId(),value);
    }

    // 团队行串行化加人、换队长、创建作品和最终提交。
    public Long lock(Long id) {
        var ids=db.queryForList("select leader_id from biz_team"+SCOPE+" for update",Long.class,getSchoolId(),getContestId(),id);
        if (ids.isEmpty()) throw new ServiceException("团队不存在");
        return ids.get(0);
    }

    private int count(Long id, String table, String condition) {
        return db.queryForObject("select count(*) from "+table+SCOPE+condition,Integer.class,getSchoolId(),getContestId(),id);
    }

    private int pending(Long id) {
        return db.queryForObject("select count(*) from biz_team_invite where team_id=?",Integer.class,id);
    }

    public void checkMember(Long id,Long user) {
        if (db.queryForObject("select count(*) from biz_contest_confirm"+SCOPE+ACTIVE+" and user_id=?",Integer.class,
                getSchoolId(),getContestId(),id,user)!=1) throw new ServiceException("成员关系已变更，请刷新");
    }

    public void checkCapacity(Long id) {
        if (count(id,"biz_project"," and del_flag='0'") >= rules().works())
            throw new ServiceException("团队作品已达上限，请到团队作品中编辑已有草稿");
    }

    public void bump(Long id) {
        db.update("update biz_team set roster_version=roster_version+1"+SCOPE,getSchoolId(),getContestId(),id);
    }

    public boolean isReady(Long id) {
        int size=count(id,"biz_contest_confirm",ACTIVE);
        Rules r=rules();
        return pending(id)==0 && size>=r.min && size<=r.max;
    }

    public void ready(Long id) {
        if (!isReady(id)) throw new ServiceException("请先完成队员确认并满足参赛人数要求");
    }

    public List<Map<String,Object>> members(Long id) {
        return db.queryForList("select user_id as userId,real_name as realName from biz_contest_confirm"+SCOPE+ACTIVE+" order by confirm_id",
            getSchoolId(),getContestId(),id);
    }

    public Map<String,Object> mine() {
        var c=confirms.selectByUserId(SecurityUtils.getUserId());
        if (c==null || !"0".equals(c.confirmStatus)) return Map.of();
        Long id=c.teamId;
        var invites=c.userId.equals(c.leaderId) ? db.queryForList("select token,real_name as realName from biz_team_invite where team_id=?",id) : List.of();
        return Map.of("members",members(id),"pending",pending(id),"invites",invites,"locked",locked(id));
    }

    public List<Map<String,Object>> recent(Long id) {
        return db.queryForList("select l.log_id,l.oper_name,l.oper_time,l.detail from biz_project_log l join biz_project p using(project_id,school_id,contest_id) where p.school_id=? and p.contest_id=? and p.team_id=? and p.del_flag='0' order by l.log_id desc limit 5",getSchoolId(),getContestId(),id);
    }

    public String invitedTeam(String token) {
        var names=db.queryForList("select t.team_name from biz_team_invite i join biz_team t using(team_id) where t.school_id=? and t.contest_id=? and i.token=?",
            String.class,getSchoolId(),getContestId(),token);
        if (names.isEmpty()) throw new ServiceException("邀请无效或已使用");
        return names.get(0);
    }

    public Long accept(ContestConfirm form) {
        var ids=db.queryForList("select t.team_id from biz_team_invite i join biz_team t using(team_id) where t.school_id=? and t.contest_id=? and i.token=?",
            Long.class,getSchoolId(),getContestId(),form.invite);
        if (ids.isEmpty()) throw new ServiceException("邀请无效或已使用");
        Long id=ids.get(0);
        lock(id);
        requireMutable(id);
        bump(id);
        if (count(id,"biz_contest_confirm",ACTIVE)>=rules().max) throw new ServiceException("队伍已满");
        if (db.update("delete from biz_team_invite where team_id=? and token=? and real_name=? and student_no=?",id,form.invite,form.realName,form.studentNo)!=1)
            throw new ServiceException("邀请失效或姓名、学号与邀请不符");
        return id;
    }

    private boolean locked(Long id) {
        return count(id,"biz_project"," and del_flag='0' and status not in ('draft','rejected')")>0;
    }

    public void requireMutable(Long id) {
        if (locked(id))
            throw new ServiceException("作品已提交，不能变更队伍");
    }

    public void checkSeat(Long id) {
        if (pending(id)+members(id).size()>=rules().max) throw new ServiceException("含邀请人数已满");
    }

    @Transactional
    public void change(Long id, String action, ContestConfirm input, boolean admin) {
        Long leader=lock(id);
        var owner=confirms.selectByUserId(leader);
        if (owner==null || !"0".equals(owner.confirmStatus)) throw new ServiceException("队伍已退赛");
        if (!admin && (!leader.equals(SecurityUtils.getUserId()) || !"self".equals(owner.source))) throw new ServiceException("仅自主报名队长可操作");
        Object[] scope={getSchoolId(),getContestId(),id};
        requireMutable(id);
        bump(id);
        switch (action) {
            case "invite" -> {
                ContestService.validateEntry(input);
                if (confirms.selectByStudentNo(input.studentNo)!=null) throw new ServiceException("此学号已有报名记录");
                if (db.queryForObject("select count(*) from biz_team_invite where team_id=? and student_no=?",Integer.class,id,input.studentNo)>0)
                    throw new ServiceException("已邀请该成员，请复制现有链接");
                checkSeat(id);
                db.update("insert into biz_team_invite values(?,?,?,?)",UUID.randomUUID().toString().replace("-",""),id,input.realName,input.studentNo);
            }
            case "cancel" -> db.update("delete from biz_team_invite where team_id=? and token=?",id,input.invite);
            case "rename" -> {
                try {
                    db.update("update biz_team set team_name=?"+SCOPE,name(input.teamName),getSchoolId(),getContestId(),id);
                } catch (DuplicateKeyException e) { throw new ServiceException("本赛事已有同名团队"); }
            }
            case "clear" -> {
                if (!admin) throw new ServiceException("仅管理员可清理过期邀请");
                db.update("delete from biz_team_invite where team_id=?",id);
            }
            case "transfer","remove" -> {
                var c=confirms.selectByUserId(input.userId);
                if (c==null || !id.equals(c.teamId) || leader.equals(c.userId) || !"0".equals(c.confirmStatus)) throw new ServiceException("请选择本队队员");
                if ("remove".equals(action)) confirms.deleteByUser(c.userId);
                else {
                    db.update("update biz_team set leader_id=?"+SCOPE,c.userId,getSchoolId(),getContestId(),id);
                    db.update("update biz_project set user_id=?,leader_name=?,leader_no=?,revision=revision+1"+SCOPE,c.userId,c.realName,c.studentNo,getSchoolId(),getContestId(),id);
                }
            }
            case "quit" -> {
                db.update("update biz_contest_confirm set confirm_status='1',quit_time=now()"+SCOPE,scope);
                db.update("delete from biz_team_invite where team_id=?",id);
            }
            default -> throw new ServiceException("未知团队操作");
        }
    }
}
