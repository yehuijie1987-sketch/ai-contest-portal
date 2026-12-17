package com.ruoyi.contest.mapper;

import java.util.List;
import org.apache.ibatis.annotations.*;
import com.ruoyi.contest.domain.ProjectLog;
import com.ruoyi.contest.tenant.SchoolContext;

public interface ProjectLogMapper {

    default int insert(ProjectLog log) {
        log.schoolId = SchoolContext.getSchoolId();
        log.contestId = SchoolContext.getContestId();
        return insertBySchool(log, log.schoolId, log.contestId);
    }

    @Insert("insert into biz_project_log (school_id, contest_id, project_id, oper_user_id, oper_name, action, detail, oper_time) " +
            "values (#{schoolId}, #{contestId}, #{log.projectId}, #{log.operUserId}, #{log.operName}, #{log.action}, #{log.detail}, sysdate())")
    int insertBySchool(@Param("log") ProjectLog log, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default List<ProjectLog> selectByProject(Long projectId) {
        return selectByProjectBySchool(projectId, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select * from biz_project_log where project_id = #{projectId} and school_id = #{schoolId} and contest_id = #{contestId} order by log_id desc")
    List<ProjectLog> selectByProjectBySchool(@Param("projectId") Long projectId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int deleteByProject(Long projectId) {
        return deleteByProjectBySchool(projectId, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Delete("delete from biz_project_log where project_id = #{projectId} and school_id = #{schoolId} and contest_id = #{contestId}")
    int deleteByProjectBySchool(@Param("projectId") Long projectId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);
}
