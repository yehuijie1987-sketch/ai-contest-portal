package com.ruoyi.contest.mapper;

import java.util.List;
import org.apache.ibatis.annotations.*;
import com.ruoyi.contest.domain.School;

public interface SchoolMapper {
    @Select("select * from biz_school where school_id=#{id}")
    School selectById(Long id);

    @Select("select * from biz_school where school_code=#{code}")
    School selectByCode(String code);

    @Select("select * from biz_school order by school_id")
    List<School> selectAll();

    @Insert("insert into biz_school (school_code, school_name, status, remark, create_time) values (#{schoolCode}, #{schoolName}, #{status}, #{remark}, sysdate())")
    @Options(useGeneratedKeys = true, keyProperty = "schoolId")
    int insert(School school);

    @Update("update biz_school set school_name=#{schoolName}, status=#{status}, remark=#{remark}, update_time=sysdate() where school_id=#{schoolId}")
    int update(School school);

    @Select("select count(*) from biz_school_admin where school_id=#{schoolId} and user_id=#{userId}")
    int countAdmin(@Param("schoolId") Long schoolId, @Param("userId") Long userId);

    @Insert("insert ignore into biz_school_admin (school_id, user_id, create_time) values (#{schoolId}, #{userId}, sysdate())")
    int insertAdmin(@Param("schoolId") Long schoolId, @Param("userId") Long userId);

    @Delete("delete from biz_school_admin where school_id=#{schoolId} and user_id=#{userId}")
    int deleteAdmin(@Param("schoolId") Long schoolId, @Param("userId") Long userId);

    @Select("select user_id from biz_school_admin where school_id=#{schoolId}")
    List<Long> selectAdminIds(Long schoolId);

    @Select("select (select count(*) from biz_project where school_id=#{schoolId} and del_flag='0') + (select count(*) from biz_contest_stage where school_id=#{schoolId}) + (select count(*) from biz_expert where school_id=#{schoolId}) + (select count(*) from biz_form_field where school_id=#{schoolId}) + (select count(*) from biz_awards_config where school_id=#{schoolId}) + (select count(*) from biz_contest_confirm where school_id=#{schoolId}) + (select count(*) from biz_podcast_material where school_id=#{schoolId}) + (select count(*) from biz_contest_event where school_id=#{schoolId})")
    int countRelations(Long schoolId);

    @Delete("delete from biz_school_admin where school_id=#{schoolId}")
    int deleteAdminsBySchool(Long schoolId);

    @Delete("delete from biz_school where school_id=#{schoolId}")
    int deleteById(Long schoolId);
}
