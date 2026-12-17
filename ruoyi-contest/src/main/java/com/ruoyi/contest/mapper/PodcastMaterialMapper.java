package com.ruoyi.contest.mapper;

import java.util.List;
import org.apache.ibatis.annotations.*;
import com.ruoyi.contest.domain.PodcastMaterial;
import com.ruoyi.contest.tenant.SchoolContext;

public interface PodcastMaterialMapper {

    default List<PodcastMaterial> selectList(PodcastMaterial query) {
        query.schoolId = SchoolContext.getSchoolId();
        query.contestId = SchoolContext.getContestId();
        return selectListBySchoolAndContest(query);
    }

    @Select("<script>select * from biz_podcast_material " +
            "<where>and school_id = #{schoolId} and contest_id = #{contestId}<if test='title != null and title != \"\"'> and title like concat('%', #{title}, '%')</if>" +
            "<if test='publishStatus != null and publishStatus != \"\"'> and publish_status = #{publishStatus}</if></where> " +
            "order by sort_order, podcast_id desc</script>")
    List<PodcastMaterial> selectListBySchoolAndContest(PodcastMaterial query);

    default PodcastMaterial selectById(Long id) {
        return selectByIdAndSchoolAndContest(id, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select * from biz_podcast_material where podcast_id = #{id} and school_id = #{schoolId} and contest_id = #{contestId}")
    PodcastMaterial selectByIdAndSchoolAndContest(@Param("id") Long id, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int insert(PodcastMaterial podcast) {
        podcast.schoolId = SchoolContext.getSchoolId();
        podcast.contestId = SchoolContext.getContestId();
        return insertBySchoolAndContest(podcast);
    }

    @Insert("insert into biz_podcast_material (title, description, audio_url, cover_url, duration, publish_status, publish_time, sort_order, create_by, create_time, school_id, contest_id) " +
            "values (#{title}, #{description}, #{audioUrl}, #{coverUrl}, #{duration}, #{publishStatus}, #{publishTime}, #{sortOrder}, #{createBy}, sysdate(), #{schoolId}, #{contestId})")
    @Options(useGeneratedKeys = true, keyProperty = "podcastId")
    int insertBySchoolAndContest(PodcastMaterial podcast);

    default int update(PodcastMaterial podcast) {
        podcast.schoolId = SchoolContext.getSchoolId();
        podcast.contestId = SchoolContext.getContestId();
        return updateBySchoolAndContest(podcast);
    }

    @Update("update biz_podcast_material set title=#{title}, description=#{description}, audio_url=#{audioUrl}, cover_url=#{coverUrl}, " +
            "duration=#{duration}, publish_status=#{publishStatus}, publish_time=#{publishTime}, sort_order=#{sortOrder}, update_by=#{updateBy}, update_time=sysdate() " +
            "where podcast_id=#{podcastId} and school_id=#{schoolId} and contest_id=#{contestId}")
    int updateBySchoolAndContest(PodcastMaterial podcast);

    default int deleteById(Long id) {
        return deleteByIdAndSchoolAndContest(id, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Delete("delete from biz_podcast_material where podcast_id = #{id} and school_id = #{schoolId} and contest_id = #{contestId}")
    int deleteByIdAndSchoolAndContest(@Param("id") Long id, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int incrPlay(Long id) {
        return incrPlayBySchoolAndContest(id, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Update("update biz_podcast_material set play_count = play_count + 1 where podcast_id = #{id} and school_id = #{schoolId} and contest_id = #{contestId}")
    int incrPlayBySchoolAndContest(@Param("id") Long id, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int addFavoriteCount(Long id, int delta) {
        return addFavoriteCountBySchoolAndContest(id, delta, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Update("update biz_podcast_material set favorite_count = favorite_count + #{delta} where podcast_id = #{id} and school_id = #{schoolId} and contest_id = #{contestId}")
    int addFavoriteCountBySchoolAndContest(@Param("id") Long id, @Param("delta") int delta, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);
}