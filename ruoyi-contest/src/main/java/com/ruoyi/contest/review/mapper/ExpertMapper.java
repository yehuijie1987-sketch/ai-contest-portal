package com.ruoyi.contest.review.mapper;

import java.util.List;
import org.apache.ibatis.annotations.*;
import com.ruoyi.contest.review.domain.Expert;
import com.ruoyi.contest.tenant.SchoolContext;

public interface ExpertMapper {

    default List<Expert> selectList(Expert query) {
        query.schoolId = SchoolContext.getSchoolId();
        query.contestId = SchoolContext.getContestId();
        return selectListWithSchool(query);
    }

    @Select("<script>select e.*, g.group_name, u.user_name from biz_expert e " +
            "left join biz_expert_group g on g.group_id=e.group_id and g.school_id=e.school_id and g.contest_id=e.contest_id " +
            "left join sys_user u on u.user_id=e.user_id " +
            "<where>and e.school_id=#{schoolId} and e.contest_id=#{contestId}<if test='realName != null and realName != \"\"'> and e.real_name like concat('%',#{realName},'%')</if>" +
            "<if test='category != null and category != \"\"'> and e.category=#{category}</if>" +
            "<if test='groupId != null'> and e.group_id=#{groupId}</if></where> order by e.expert_id</script>")
    List<Expert> selectListWithSchool(Expert query);

    default Expert selectByUserId(Long userId) {
        return selectByUserIdWithSchool(userId, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select e.*, g.group_name from biz_expert e " +
            "left join biz_expert_group g on g.group_id=e.group_id and g.school_id=e.school_id and g.contest_id=e.contest_id " +
            "where e.school_id=#{schoolId} and e.contest_id=#{contestId} and e.user_id=#{userId}")
    Expert selectByUserIdWithSchool(@Param("userId") Long userId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default Expert selectById(Long expertId) {
        return selectByIdWithSchool(expertId, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select e.*, g.group_name from biz_expert e " +
            "left join biz_expert_group g on g.group_id=e.group_id and g.school_id=e.school_id and g.contest_id=e.contest_id " +
            "where e.school_id=#{schoolId} and e.contest_id=#{contestId} and e.expert_id=#{expertId}")
    Expert selectByIdWithSchool(@Param("expertId") Long expertId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default List<Expert> selectUngrouped() {
        return selectUngroupedWithSchool(SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select * from biz_expert where school_id=#{schoolId} and contest_id=#{contestId} and group_id is null order by expert_id")
    List<Expert> selectUngroupedWithSchool(@Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default List<Expert> selectAll() {
        return selectAllWithSchool(SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select * from biz_expert where school_id=#{schoolId} and contest_id=#{contestId} order by expert_id")
    List<Expert> selectAllWithSchool(@Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int insert(Expert e) {
        e.schoolId = SchoolContext.getSchoolId();
        e.contestId = SchoolContext.getContestId();
        return insertWithSchool(e);
    }

    @Insert("insert into biz_expert (school_id, contest_id, user_id, real_name, category, unit, group_id, create_time) values (#{schoolId},#{contestId},#{userId},#{realName},#{category},#{unit},#{groupId},sysdate())")
    @Options(useGeneratedKeys = true, keyProperty = "expertId")
    int insertWithSchool(Expert e);

    default int updateGroup(@Param("expertId") Long expertId, @Param("groupId") Long groupId) {
        return updateGroupWithSchool(expertId, groupId, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Update("update biz_expert set group_id=#{groupId} where expert_id=#{expertId} and school_id=#{schoolId} and contest_id=#{contestId}")
    int updateGroupWithSchool(@Param("expertId") Long expertId, @Param("groupId") Long groupId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int batchUpdateGroup(@Param("ids") List<Long> ids, @Param("groupId") Long groupId) {
        return batchUpdateGroupWithSchool(ids, groupId, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Update("<script>update biz_expert set group_id=#{groupId} where school_id=#{schoolId} and contest_id=#{contestId} and expert_id in <foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach></script>")
    int batchUpdateGroupWithSchool(@Param("ids") List<Long> ids, @Param("groupId") Long groupId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int deleteById(Long expertId) {
        return deleteByIdWithSchool(expertId, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Delete("delete from biz_expert where expert_id=#{expertId} and school_id=#{schoolId} and contest_id=#{contestId}")
    int deleteByIdWithSchool(@Param("expertId") Long expertId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int countByGroup(Long groupId) {
        return countByGroupWithSchool(groupId, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select count(*) from biz_expert where group_id=#{groupId} and school_id=#{schoolId} and contest_id=#{contestId}")
    int countByGroupWithSchool(@Param("groupId") Long groupId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);
}
