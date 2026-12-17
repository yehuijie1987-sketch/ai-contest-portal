package com.ruoyi.contest.mapper;

import java.util.List;
import org.apache.ibatis.annotations.*;
import com.ruoyi.contest.domain.Favorite;
import com.ruoyi.contest.tenant.SchoolContext;

public interface FavoriteMapper {

    default int insertIgnore(Favorite favorite) {
        favorite.schoolId = SchoolContext.getSchoolId();
        favorite.contestId = SchoolContext.getContestId();
        return insertIgnoreBySchool(favorite, favorite.schoolId, favorite.contestId);
    }

    @Insert("insert ignore into biz_favorite (school_id, contest_id, project_id, user_id, create_time) values (#{schoolId}, #{contestId}, #{favorite.projectId}, #{favorite.userId}, sysdate())")
    int insertIgnoreBySchool(@Param("favorite") Favorite favorite, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int delete(Long userId, Long projectId) {
        return deleteBySchool(userId, projectId, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Delete("delete from biz_favorite where user_id = #{userId} and project_id = #{projectId} and school_id = #{schoolId} and contest_id = #{contestId}")
    int deleteBySchool(@Param("userId") Long userId, @Param("projectId") Long projectId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int exists(Long userId, Long projectId) {
        return existsBySchool(userId, projectId, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select count(*) from biz_favorite where user_id = #{userId} and project_id = #{projectId} and school_id = #{schoolId} and contest_id = #{contestId}")
    int existsBySchool(@Param("userId") Long userId, @Param("projectId") Long projectId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default List<Favorite> selectMine(Long userId) {
        return selectMineBySchool(userId, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select f.*, p.project_name, p.cover_url, p.track from biz_favorite f " +
            "join biz_project p on p.project_id = f.project_id and p.school_id = #{schoolId} and p.contest_id = #{contestId} and p.del_flag = '0' " +
            "where f.user_id = #{userId} and f.school_id = #{schoolId} and f.contest_id = #{contestId} order by f.favorite_id desc")
    List<Favorite> selectMineBySchool(@Param("userId") Long userId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default long countByProject(Long projectId) {
        return countByProjectBySchool(projectId, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select count(*) from biz_favorite where project_id = #{projectId} and school_id = #{schoolId} and contest_id = #{contestId}")
    long countByProjectBySchool(@Param("projectId") Long projectId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int deleteByProject(Long projectId) {
        return deleteByProjectBySchool(projectId, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Delete("delete from biz_favorite where project_id = #{projectId} and school_id = #{schoolId} and contest_id = #{contestId}")
    int deleteByProjectBySchool(@Param("projectId") Long projectId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);
}
