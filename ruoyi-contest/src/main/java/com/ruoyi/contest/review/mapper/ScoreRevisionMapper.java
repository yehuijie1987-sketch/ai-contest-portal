package com.ruoyi.contest.review.mapper;

import java.util.List;
import org.apache.ibatis.annotations.*;
import com.ruoyi.contest.review.domain.ScoreRevision;
import com.ruoyi.contest.tenant.SchoolContext;

public interface ScoreRevisionMapper {

    default int insert(ScoreRevision r) {
        r.schoolId = SchoolContext.getSchoolId();
        r.contestId = SchoolContext.getContestId();
        return insertWithSchool(r);
    }

    @Insert("insert into biz_score_revision (school_id, contest_id, project_id, expert_id, snapshot, create_time) values (#{schoolId},#{contestId},#{projectId},#{expertId},#{snapshot},sysdate())")
    int insertWithSchool(ScoreRevision r);

    default List<ScoreRevision> selectByProject(Long projectId) {
        return selectByProjectWithSchool(projectId, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select r.* from biz_score_revision r join biz_project p on p.project_id=r.project_id " +
            "where p.school_id=#{schoolId} and p.contest_id=#{contestId} and r.project_id=#{projectId} order by r.revision_id desc")
    List<ScoreRevision> selectByProjectWithSchool(@Param("projectId") Long projectId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int deleteByExpert(Long expertId) {
        return deleteByExpertWithSchool(expertId, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Delete("delete r from biz_score_revision r join biz_project p on p.project_id=r.project_id " +
            "where p.school_id=#{schoolId} and p.contest_id=#{contestId} and r.expert_id=#{expertId}")
    int deleteByExpertWithSchool(@Param("expertId") Long expertId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int deleteByProject(Long projectId) {
        return deleteByProjectWithSchool(projectId, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Delete("delete r from biz_score_revision r join biz_project p on p.project_id=r.project_id " +
            "where p.school_id=#{schoolId} and p.contest_id=#{contestId} and r.project_id=#{projectId}")
    int deleteByProjectWithSchool(@Param("projectId") Long projectId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);
}
