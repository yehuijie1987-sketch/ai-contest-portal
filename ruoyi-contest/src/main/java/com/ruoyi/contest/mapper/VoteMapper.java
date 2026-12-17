package com.ruoyi.contest.mapper;

import java.util.List;
import org.apache.ibatis.annotations.*;
import com.ruoyi.contest.domain.Vote;
import com.ruoyi.contest.tenant.SchoolContext;

public interface VoteMapper {

    /** 单实例或多实例均同步落票；撤回后重投复用唯一记录，数据库时钟保证事件顺序 */
    default int upsert(Vote vote) {
        vote.schoolId = SchoolContext.getSchoolId();
        vote.contestId = SchoolContext.getContestId();
        return upsertBySchool(vote, vote.schoolId, vote.contestId);
    }

    @Insert("insert into biz_vote (school_id, contest_id, project_id, user_id, status, ip, device_id, vote_time) " +
            "values (#{schoolId}, #{contestId}, #{vote.projectId}, #{vote.userId}, '0', #{vote.ip}, #{vote.deviceId}, sysdate(3)) " +
            "on duplicate key update status='0', vote_time=sysdate(3), revoke_time=null, ip=values(ip), device_id=values(device_id)")
    int upsertBySchool(@Param("vote") Vote vote, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int revoke(Long userId, Long projectId) {
        return revokeBySchool(userId, projectId, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Update("update biz_vote set status='1', revoke_time=sysdate(3) where user_id=#{userId} and project_id=#{projectId} and school_id=#{schoolId} and contest_id=#{contestId} and status='0'")
    int revokeBySchool(@Param("userId") Long userId, @Param("projectId") Long projectId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default List<Vote> selectList(Vote query) {
        query.schoolId = SchoolContext.getSchoolId();
        query.contestId = SchoolContext.getContestId();
        return selectListBySchool(query, query.schoolId, query.contestId);
    }

    @Select("<script>select v.*, p.project_name, u.nick_name from biz_vote v " +
            "left join biz_project p on p.project_id = v.project_id and p.school_id = #{schoolId} and p.contest_id = #{contestId} " +
            "left join sys_user u on u.user_id = v.user_id " +
            "<where>v.school_id = #{schoolId} and v.contest_id = #{contestId}" +
            "<if test='query.projectId != null'> and v.project_id = #{query.projectId}</if>" +
            "<if test='query.userId != null'> and v.user_id = #{query.userId}</if>" +
            "<if test='query.status != null and query.status != \"\"'> and v.status = #{query.status}</if></where> " +
            "order by v.vote_id desc</script>")
    List<Vote> selectListBySchool(@Param("query") Vote query, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default long countByProject(Long projectId) {
        return countByProjectBySchool(projectId, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select count(*) from biz_vote where project_id = #{projectId} and school_id = #{schoolId} and contest_id = #{contestId} and status = '0'")
    long countByProjectBySchool(@Param("projectId") Long projectId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default long countByUser(Long userId) {
        return countByUserBySchool(userId, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select count(*) from biz_vote where user_id = #{userId} and school_id = #{schoolId} and contest_id = #{contestId} and status = '0'")
    long countByUserBySchool(@Param("userId") Long userId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default List<Vote> selectAllValid() {
        return selectAllValidBySchool(SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select user_id, project_id, vote_time from biz_vote where school_id = #{schoolId} and contest_id = #{contestId} and status = '0'")
    List<Vote> selectAllValidBySchool(@Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default List<Vote> selectByIds(Long[] ids) {
        return selectByIdsBySchool(ids, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("<script>select * from biz_vote where school_id = #{schoolId} and contest_id = #{contestId} and vote_id in <foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach></script>")
    List<Vote> selectByIdsBySchool(@Param("ids") Long[] ids, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int deleteByIds(Long[] ids) {
        return deleteByIdsBySchool(ids, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Delete("<script>delete from biz_vote where school_id = #{schoolId} and contest_id = #{contestId} and vote_id in <foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach></script>")
    int deleteByIdsBySchool(@Param("ids") Long[] ids, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default List<Vote> selectValidByProject(Long projectId) {
        return selectValidByProjectBySchool(projectId, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select user_id, project_id, vote_time from biz_vote where project_id = #{projectId} and school_id = #{schoolId} and contest_id = #{contestId} and status = '0'")
    List<Vote> selectValidByProjectBySchool(@Param("projectId") Long projectId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default Vote selectByUserProject(Long userId, Long projectId) {
        return selectByUserProjectBySchool(userId, projectId, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select * from biz_vote where user_id = #{userId} and project_id = #{projectId} and school_id = #{schoolId} and contest_id = #{contestId}")
    Vote selectByUserProjectBySchool(@Param("userId") Long userId, @Param("projectId") Long projectId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int deleteByProject(Long projectId) {
        return deleteByProjectBySchool(projectId, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Delete("delete from biz_vote where project_id = #{projectId} and school_id = #{schoolId} and contest_id = #{contestId}")
    int deleteByProjectBySchool(@Param("projectId") Long projectId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);
}
