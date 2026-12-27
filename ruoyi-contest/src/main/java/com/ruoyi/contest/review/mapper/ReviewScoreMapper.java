package com.ruoyi.contest.review.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.*;
import com.ruoyi.contest.review.domain.ReviewScore;
import com.ruoyi.contest.tenant.SchoolContext;

public interface ReviewScoreMapper {

    default ReviewScore selectByProjectExpert(@Param("projectId") Long projectId, @Param("expertId") Long expertId) {
        return selectByProjectExpertWithSchool(projectId, expertId, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select s.*, p.project_name, p.track project_track, e.real_name expert_name from biz_review_score s " +
            "join biz_project p on p.project_id=s.project_id " +
            "left join biz_expert e on e.user_id=s.expert_id and e.school_id=#{schoolId} and e.contest_id=#{contestId} " +
            "where p.school_id=#{schoolId} and p.contest_id=#{contestId} and s.project_id=#{projectId} and s.expert_id=#{expertId}")
    ReviewScore selectByProjectExpertWithSchool(@Param("projectId") Long projectId, @Param("expertId") Long expertId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default List<ReviewScore> selectByProject(Long projectId) {
        return selectByProjectWithSchool(projectId, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select s.*, p.project_name, p.track project_track, e.real_name expert_name from biz_review_score s " +
            "join biz_project p on p.project_id=s.project_id " +
            "left join biz_expert e on e.user_id=s.expert_id and e.school_id=#{schoolId} and e.contest_id=#{contestId} " +
            "where p.school_id=#{schoolId} and p.contest_id=#{contestId} and s.project_id=#{projectId} order by s.expert_id")
    List<ReviewScore> selectByProjectWithSchool(@Param("projectId") Long projectId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int countEffectiveByProject(Long projectId) {
        return countEffectiveByProjectWithSchool(projectId, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select count(*) from biz_review_score s join biz_project p on p.project_id=s.project_id " +
            "where p.school_id=#{schoolId} and p.contest_id=#{contestId} and p.del_flag='0' " +
            "and s.project_id=#{projectId} and s.total is not null")
    int countEffectiveByProjectWithSchool(@Param("projectId") Long projectId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default List<ReviewScore> selectByExpert(Long expertId) {
        return selectByExpertWithSchool(expertId, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select s.*, p.project_name, p.track project_track from biz_review_score s " +
            "join biz_project p on p.project_id=s.project_id " +
            "where p.school_id=#{schoolId} and p.contest_id=#{contestId} and s.expert_id=#{expertId} order by s.update_time desc")
    List<ReviewScore> selectByExpertWithSchool(@Param("expertId") Long expertId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int upsert(ReviewScore s) {
        s.schoolId = SchoolContext.getSchoolId();
        s.contestId = SchoolContext.getContestId();
        return upsertWithSchool(s);
    }

    @Insert("insert into biz_review_score (plan_version,expert_weight,school_id, contest_id, project_id, expert_id, subs, d1,d2,d3,d4,d5,d6, total, deductions, deduction_total, redlines, redline_note, comment, create_time, update_time) " +
            "values (#{planVersion},#{expertWeight},#{schoolId},#{contestId},#{projectId},#{expertId},#{subs},#{d1},#{d2},#{d3},#{d4},#{d5},#{d6},#{total},#{deductions},#{deductionTotal},#{redlines},#{redlineNote},#{comment},sysdate(),sysdate()) " +
            "on duplicate key update plan_version=#{planVersion},expert_weight=#{expertWeight},subs=#{subs},d1=#{d1},d2=#{d2},d3=#{d3},d4=#{d4},d5=#{d5},d6=#{d6},total=#{total},deductions=#{deductions},deduction_total=#{deductionTotal},redlines=#{redlines},redline_note=#{redlineNote},comment=#{comment},update_time=sysdate()")
    int upsertWithSchool(ReviewScore s);

    default int deleteByExpert(Long expertId) {
        return deleteByExpertWithSchool(expertId, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Delete("delete s from biz_review_score s join biz_project p on p.project_id=s.project_id where p.school_id=#{schoolId} and p.contest_id=#{contestId} and s.expert_id=#{expertId}")
    int deleteByExpertWithSchool(@Param("expertId") Long expertId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int deleteByProject(Long projectId) {
        return deleteByProjectWithSchool(projectId, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Delete("delete s from biz_review_score s join biz_project p on p.project_id=s.project_id where p.school_id=#{schoolId} and p.contest_id=#{contestId} and s.project_id=#{projectId}")
    int deleteByProjectWithSchool(@Param("projectId") Long projectId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    @Select("select project_id,total,expert_weight,redlines from biz_review_score where school_id=#{school} and contest_id=#{contest}")
    List<ReviewScore> totals(@Param("school") Long school,@Param("contest") Long contest);

    /** 排名：每作品专家平均分 + 评分人数 + 分差 */
    default List<Map<String, Object>> ranking(@Param("track") String track) {
        return rankingWithSchool(track, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("<script>select s.project_id, p.project_name, p.track, p.leader_name, p.review_status,p.final_score, " +
            "(select count(*) from biz_vote v where v.project_id=s.project_id and v.status='0') valid_votes, round(avg(s.total),2) avg_score, count(s.total) score_count, round(max(s.total)-min(s.total),2) score_spread " +
            "from biz_review_score s join biz_project p on p.project_id=s.project_id " +
            "where p.school_id=#{schoolId} and p.contest_id=#{contestId} and p.del_flag='0' and p.review_status!='dq' " +
            "<if test='track != null and track != \"\"'> and p.track=#{track}</if> " +
            "group by s.project_id, p.project_name, p.track, p.leader_name, p.review_status,p.final_score " +
            "order by avg_score desc</script>")
    List<Map<String, Object>> rankingWithSchool(@Param("track") String track, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);
}
