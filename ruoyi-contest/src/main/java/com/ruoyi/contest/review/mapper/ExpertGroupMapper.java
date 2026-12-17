package com.ruoyi.contest.review.mapper;

import java.util.List;
import org.apache.ibatis.annotations.*;
import com.ruoyi.contest.review.domain.ExpertGroup;
import com.ruoyi.contest.tenant.SchoolContext;

public interface ExpertGroupMapper {

    default List<ExpertGroup> selectAll() {
        return selectAllWithSchool(SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select g.*, (select count(*) from biz_expert e where e.group_id=g.group_id and e.school_id=#{schoolId} and e.contest_id=#{contestId}) member_count, " +
            "(select count(*) from biz_project p where p.review_group_id=g.group_id and p.del_flag='0' and p.school_id=#{schoolId} and p.contest_id=#{contestId}) work_count " +
            "from biz_expert_group g where g.school_id=#{schoolId} and g.contest_id=#{contestId} order by g.group_id")
    List<ExpertGroup> selectAllWithSchool(@Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default ExpertGroup selectById(Long groupId) {
        return selectByIdWithSchool(groupId, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select * from biz_expert_group where group_id=#{groupId} and school_id=#{schoolId} and contest_id=#{contestId}")
    ExpertGroup selectByIdWithSchool(@Param("groupId") Long groupId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int insert(ExpertGroup g) {
        g.schoolId = SchoolContext.getSchoolId();
        g.contestId = SchoolContext.getContestId();
        return insertWithSchool(g);
    }

    @Insert("insert into biz_expert_group (school_id, contest_id, group_name, create_time) values (#{schoolId}, #{contestId}, #{groupName}, sysdate())")
    @Options(useGeneratedKeys = true, keyProperty = "groupId")
    int insertWithSchool(ExpertGroup g);

    default int deleteById(Long groupId) {
        return deleteByIdWithSchool(groupId, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Delete("delete from biz_expert_group where group_id=#{groupId} and school_id=#{schoolId} and contest_id=#{contestId}")
    int deleteByIdWithSchool(@Param("groupId") Long groupId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int count() {
        return countWithSchool(SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select count(*) from biz_expert_group where school_id=#{schoolId} and contest_id=#{contestId}")
    int countWithSchool(@Param("schoolId") Long schoolId, @Param("contestId") Long contestId);
}
