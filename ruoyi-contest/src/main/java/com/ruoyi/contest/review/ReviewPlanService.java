package com.ruoyi.contest.review;

import java.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.alibaba.fastjson2.JSON;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import static com.ruoyi.contest.tenant.SchoolContext.*;

@Service
public class ReviewPlanService {
    @Autowired private JdbcTemplate db;
    private static final String SCOPE=" where school_id=? and contest_id=?";
    private static final String TRACK=SCOPE+" and track=?";

    public void lockEvent() {
        db.queryForObject("select contest_id from biz_contest_event"+SCOPE+" for update",Long.class,getSchoolId(),getContestId());
    }

    public Map<String,ReviewPlan> all() {
        Map<String,ReviewPlan> plans=new TreeMap<>();
        for (String key:List.of("A","B")) plans.put(key,ReviewPlan.defaultPlan(key));
        db.query("select track,config from biz_review_plan"+SCOPE+" and id in (select max(id) from biz_review_plan"+SCOPE+" group by track)",
            rs->{
                String key=rs.getString(1), data=rs.getString(2);
                if ("legacy".equals(data)) {
                    ReviewPlan p=ReviewPlan.defaultPlan(key);
                    p.reviewers=p.minimum=1;
                    p.missing="scale";
                    plans.put(key,p);
                } else plans.put(key,JSON.parseObject(data,ReviewPlan.class));
            },getSchoolId(),getContestId(),getSchoolId(),getContestId());
        return plans;
    }

    public ReviewPlan get(String track) {
        if (track==null) throw new ServiceException("请选择赛道");
        ReviewPlan p=all().get(track);
        if (p==null || !p.enabled) throw new ServiceException("本赛事未启用该赛道");
        return p;
    }

    public Map<String,String> tracks() {
        Map<String,String> result=new TreeMap<>();
        all().forEach((k,v)->{ if (v.enabled) result.put(k,v.trackName); });
        return result;
    }

    private List<String> locked() {
        return db.queryForList("select distinct track from biz_project p"+SCOPE+
            " and (final_score is not null or exists(select 1 from biz_review_score s where s.project_id=p.project_id))",String.class,getSchoolId(),getContestId());
    }

    public Map<String,Object> library() {
        var templates=db.query("select config from biz_review_template where school_id=? order by id desc",
            (r,n)->JSON.parseObject(r.getString(1),ReviewPlan.class),getSchoolId());
        var history=db.query("select track,version,created_by,created_at,config from biz_review_plan"+SCOPE+" and version>0 order by id desc",
            (r,n)->Map.of("track",r.getString(1),"version",r.getInt(2),"author",r.getString(3),"date",r.getString(4),"plan",JSON.parseObject(r.getString(5),ReviewPlan.class)),getSchoolId(),getContestId());
        return Map.of("plans",all(),"locked",locked(),"templates",templates,"presets",ReviewPlan.presets(),"history",history);
    }

    @Transactional
    public void publish(String track, ReviewPlan plan) {
        if (!track.matches("[A-Z]")) throw new ServiceException("赛道编码须为单个大写英文字母");
        lockEvent();
        if (locked().contains(track)) throw new ServiceException("本赛道已开始评分，规则已锁定");
        var plans=all();
        ReviewPlan old=plans.get(track);
        if (plan.version!=(old==null?0:old.version)) throw new ServiceException("方案已更新，请刷新页面");
        plan.validate();
        if (!plan.enabled && (db.queryForObject("select count(*) from biz_project"+TRACK+" and del_flag='0'",Integer.class,getSchoolId(),getContestId(),track)>0
            || plans.entrySet().stream().noneMatch(e->!e.getKey().equals(track) && e.getValue().enabled)))
            throw new ServiceException("有作品的赛道不能停用，赛事至少保留一条赛道");
        plan.version++;
        db.update("insert into biz_review_plan(school_id,contest_id,track,version,config,created_by) values(?,?,?,?,?,?)",
            getSchoolId(),getContestId(),track,plan.version,JSON.toJSONString(plan),SecurityUtils.getUsername());
    }

    public void template(ReviewPlan plan) {
        plan.validate();
        plan.version=0;
        try {
            db.update("insert into biz_review_template(school_id,title,config) values(?,?,?)",getSchoolId(),plan.title,JSON.toJSONString(plan));
        } catch (org.springframework.dao.DuplicateKeyException e) { throw new ServiceException("本校已有同名模板，请换一个名称"); }
    }

    public List<Map<String,Object>> requests(Long team) {
        return db.queryForList("select p.project_id as projectId,p.project_name as projectName,s.comment as note from biz_review_score s join biz_project p using(school_id,contest_id,project_id)"+
            " where p.school_id=? and p.contest_id=? and p.team_id=? and p.final_score is null and p.review_status='normal' and p.del_flag='0'"+
            " and s.total is null and s.redlines='' and s.plan_version>0",getSchoolId(),getContestId(),team);
    }

    public void record(Long id,String action,Map<String,Object> detail) {
        if ("重新开启".equals(action) && db.queryForObject("select count(*) from biz_award_result"+SCOPE+" and project_id=?",Integer.class,getSchoolId(),getContestId(),id)>0)
            throw new ServiceException("请先处理已有获奖记录");
        db.update("insert into biz_review_decision(school_id,contest_id,project_id,action,operator_name,detail) values(?,?,?,?,?,?)",
            getSchoolId(),getContestId(),id,action,SecurityUtils.getUsername(),JSON.toJSONString(detail));
    }

    public List<Map<String,Object>> decisions(Long id) {
        return db.queryForList("select action,operator_name,created_at,detail from biz_review_decision"+SCOPE+" and project_id=? order by id desc",getSchoolId(),getContestId(),id);
    }
}
