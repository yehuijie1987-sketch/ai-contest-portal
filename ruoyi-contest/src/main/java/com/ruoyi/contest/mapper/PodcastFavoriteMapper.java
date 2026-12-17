package com.ruoyi.contest.mapper;

import org.apache.ibatis.annotations.*;
import com.ruoyi.contest.tenant.SchoolContext;

public interface PodcastFavoriteMapper {

    default int insertIgnore(Long podcastId, Long userId) {
        return insertIgnoreBySchoolAndContest(podcastId, userId, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Insert("insert ignore into biz_podcast_favorite (podcast_id, user_id, create_time, school_id, contest_id) values (#{podcastId}, #{userId}, sysdate(), #{schoolId}, #{contestId})")
    int insertIgnoreBySchoolAndContest(@Param("podcastId") Long podcastId, @Param("userId") Long userId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int delete(Long userId, Long podcastId) {
        return deleteBySchoolAndContest(userId, podcastId, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Delete("delete from biz_podcast_favorite where user_id = #{userId} and podcast_id = #{podcastId} and school_id = #{schoolId} and contest_id = #{contestId}")
    int deleteBySchoolAndContest(@Param("userId") Long userId, @Param("podcastId") Long podcastId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int exists(Long userId, Long podcastId) {
        return existsBySchoolAndContest(userId, podcastId, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select count(*) from biz_podcast_favorite where user_id = #{userId} and podcast_id = #{podcastId} and school_id = #{schoolId} and contest_id = #{contestId}")
    int existsBySchoolAndContest(@Param("userId") Long userId, @Param("podcastId") Long podcastId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);
}