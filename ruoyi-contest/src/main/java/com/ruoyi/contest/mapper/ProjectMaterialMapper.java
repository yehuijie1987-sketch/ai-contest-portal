package com.ruoyi.contest.mapper;

import java.util.List;
import org.apache.ibatis.annotations.*;
import com.ruoyi.contest.domain.ProjectMaterial;
import com.ruoyi.contest.tenant.SchoolContext;

public interface ProjectMaterialMapper {

    default List<ProjectMaterial> selectByProject(Long projectId) {
        return selectByProjectBySchool(projectId, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select * from biz_project_material where project_id = #{projectId} and school_id = #{schoolId} and contest_id = #{contestId} order by sort_order, material_id")
    List<ProjectMaterial> selectByProjectBySchool(@Param("projectId") Long projectId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int insert(ProjectMaterial material) {
        material.schoolId = SchoolContext.getSchoolId();
        material.contestId = SchoolContext.getContestId();
        return insertBySchool(material, material.schoolId, material.contestId);
    }

    @Insert("insert into biz_project_material (school_id, contest_id, project_id, material_name, file_url, file_type, sort_order, create_time) " +
            "values (#{schoolId}, #{contestId}, #{material.projectId}, #{material.materialName}, #{material.fileUrl}, #{material.fileType}, #{material.sortOrder}, sysdate())")
    @Options(useGeneratedKeys = true, keyProperty = "material.materialId")
    int insertBySchool(@Param("material") ProjectMaterial material, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int deleteById(Long id) {
        return deleteByIdBySchool(id, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Delete("delete from biz_project_material where material_id = #{id} and school_id = #{schoolId} and contest_id = #{contestId}")
    int deleteByIdBySchool(@Param("id") Long id, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default Long selectProjectId(Long id) {
        return selectProjectIdBySchool(id, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select project_id from biz_project_material where material_id = #{id} and school_id = #{schoolId} and contest_id = #{contestId}")
    Long selectProjectIdBySchool(@Param("id") Long id, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int deleteByProject(Long projectId) {
        return deleteByProjectBySchool(projectId, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Delete("delete from biz_project_material where project_id = #{projectId} and school_id = #{schoolId} and contest_id = #{contestId}")
    int deleteByProjectBySchool(@Param("projectId") Long projectId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);
}
