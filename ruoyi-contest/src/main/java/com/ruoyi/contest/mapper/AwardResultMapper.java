package com.ruoyi.contest.mapper;

import java.util.List;
import org.apache.ibatis.annotations.*;
import com.ruoyi.contest.domain.AwardResult;
import com.ruoyi.contest.tenant.SchoolContext;

public interface AwardResultMapper {

    default List<AwardResult> selectList(AwardResult query) {
        query.schoolId = SchoolContext.getSchoolId();
        query.contestId = SchoolContext.getContestId();
        return selectListWithSchoolAndContest(query, query.contestId);
    }

    @Select("<script>select r.*, p.project_name, p.leader_name, p.track, a.award_name, a.award_level from biz_award_result r " +
            "join biz_project p on p.project_id = r.project_id and p.school_id = #{query.schoolId} and p.contest_id = #{contestId} " +
            "join biz_awards_config a on a.award_id = r.award_id and a.school_id = #{query.schoolId} and a.contest_id = #{contestId} " +
            "<where>r.school_id = #{query.schoolId} and r.contest_id = #{contestId}" +
            "<if test='query.awardId != null'> and r.award_id = #{query.awardId}</if>" +
            "<if test='query.publicityStatus != null and query.publicityStatus != \"\"'> and r.publicity_status = #{query.publicityStatus}</if>" +
            "<if test='query.track != null and query.track != \"\"'> and p.track = #{query.track}</if></where> " +
            "order by a.sort_order, r.rank_no</script>")
    List<AwardResult> selectListWithSchoolAndContest(@Param("query") AwardResult query, @Param("contestId") Long contestId);

    default AwardResult selectById(Long id) {
        return selectByIdWithSchoolAndContest(id, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select * from biz_award_result where result_id = #{id} and school_id = #{schoolId} and contest_id = #{contestId}")
    AwardResult selectByIdWithSchoolAndContest(@Param("id") Long id, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int upsert(AwardResult result) {
        result.schoolId = SchoolContext.getSchoolId();
        result.contestId = SchoolContext.getContestId();
        return upsertWithSchoolAndContest(result, result.contestId);
    }

    @Insert("insert into biz_award_result (project_id, award_id, final_score, rank_no, publicity_status, school_id, contest_id, create_time) " +
            "values (#{result.projectId}, #{result.awardId}, #{result.finalScore}, #{result.rankNo}, #{result.publicityStatus}, #{result.schoolId}, #{contestId}, sysdate()) " +
            "as new on duplicate key update award_id=new.award_id, final_score=new.final_score, rank_no=new.rank_no, update_time=sysdate()")
    int upsertWithSchoolAndContest(@Param("result") AwardResult result, @Param("contestId") Long contestId);

    default int updatePublicity(AwardResult result) {
        result.schoolId = SchoolContext.getSchoolId();
        result.contestId = SchoolContext.getContestId();
        return updatePublicityWithSchoolAndContest(result, result.contestId);
    }

    @Update("update biz_award_result set publicity_status=#{result.publicityStatus}, update_time=sysdate() " +
            "where result_id=#{result.resultId} and school_id=#{result.schoolId} and contest_id=#{contestId}")
    int updatePublicityWithSchoolAndContest(@Param("result") AwardResult result, @Param("contestId") Long contestId);

    default int deleteById(Long id) {
        return deleteByIdWithSchoolAndContest(id, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Delete("delete from biz_award_result where result_id = #{id} and school_id = #{schoolId} and contest_id = #{contestId}")
    int deleteByIdWithSchoolAndContest(@Param("id") Long id, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);
}