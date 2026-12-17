package com.ruoyi.contest.mapper;

import java.util.List;
import org.apache.ibatis.annotations.*;
import com.ruoyi.contest.domain.AwardsConfig;
import com.ruoyi.contest.tenant.SchoolContext;

public interface AwardsConfigMapper {

    default List<AwardsConfig> selectList(AwardsConfig query) {
        query.schoolId = SchoolContext.getSchoolId();
        query.contestId = SchoolContext.getContestId();
        return selectListWithSchoolAndContest(query, query.contestId);
    }

    @Select("<script>select * from biz_awards_config " +
            "<where>school_id = #{query.schoolId} and contest_id = #{contestId}" +
            "<if test='query.track != null and query.track != \"\"'> and (track = #{query.track} or track = 'ALL')</if>" +
            "<if test='query.status != null and query.status != \"\"'> and status = #{query.status}</if></where> " +
            "order by sort_order</script>")
    List<AwardsConfig> selectListWithSchoolAndContest(@Param("query") AwardsConfig query, @Param("contestId") Long contestId);

    default AwardsConfig selectById(Long id) {
        return selectByIdWithSchoolAndContest(id, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select * from biz_awards_config where award_id = #{id} and school_id = #{schoolId} and contest_id = #{contestId}")
    AwardsConfig selectByIdWithSchoolAndContest(@Param("id") Long id, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int insert(AwardsConfig award) {
        award.schoolId = SchoolContext.getSchoolId();
        award.contestId = SchoolContext.getContestId();
        return insertWithSchoolAndContest(award, award.contestId);
    }

    @Insert("insert into biz_awards_config (award_name, award_level, track, quota, description, sort_order, status, school_id, contest_id, create_time) " +
            "values (#{award.awardName}, #{award.awardLevel}, #{award.track}, #{award.quota}, #{award.description}, #{award.sortOrder}, #{award.status}, #{award.schoolId}, #{contestId}, sysdate())")
    @Options(useGeneratedKeys = true, keyProperty = "award.awardId")
    int insertWithSchoolAndContest(@Param("award") AwardsConfig award, @Param("contestId") Long contestId);

    default int update(AwardsConfig award) {
        award.schoolId = SchoolContext.getSchoolId();
        award.contestId = SchoolContext.getContestId();
        return updateWithSchoolAndContest(award, award.contestId);
    }

    @Update("update biz_awards_config set award_name=#{award.awardName}, award_level=#{award.awardLevel}, track=#{award.track}, quota=#{award.quota}, " +
            "description=#{award.description}, sort_order=#{award.sortOrder}, status=#{award.status}, update_time=sysdate() " +
            "where award_id=#{award.awardId} and school_id=#{award.schoolId} and contest_id=#{contestId}")
    int updateWithSchoolAndContest(@Param("award") AwardsConfig award, @Param("contestId") Long contestId);

    default int deleteById(Long id) {
        return deleteByIdWithSchoolAndContest(id, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Delete("delete from biz_awards_config where award_id = #{id} and school_id = #{schoolId} and contest_id = #{contestId}")
    int deleteByIdWithSchoolAndContest(@Param("id") Long id, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);
}