package com.ruoyi.contest.mapper;

import java.util.List;
import org.apache.ibatis.annotations.*;
import com.ruoyi.contest.domain.FormField;
import com.ruoyi.contest.domain.FormOption;
import com.ruoyi.contest.tenant.SchoolContext;

public interface FormConfigMapper {

    default List<FormField> selectFields(FormField query) {
        query.schoolId = SchoolContext.getSchoolId();
        query.contestId = SchoolContext.getContestId();
        return selectFieldsBySchoolAndContest(query);
    }

    @Select("<script>select * from biz_form_field " +
            "<where>and school_id = #{schoolId} and contest_id = #{contestId}<if test='status != null and status != \"\"'> and status = #{status}</if>" +
            "<if test='track != null and track != \"\"'> and (track = #{track} or track = 'ALL')</if></where> " +
            "order by sort_order</script>")
    List<FormField> selectFieldsBySchoolAndContest(FormField query);

    default FormField selectFieldById(Long id) {
        return selectFieldByIdAndSchoolAndContest(id, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select * from biz_form_field where field_id = #{id} and school_id = #{schoolId} and contest_id = #{contestId}")
    FormField selectFieldByIdAndSchoolAndContest(@Param("id") Long id, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int insertField(FormField field) {
        field.schoolId = SchoolContext.getSchoolId();
        field.contestId = SchoolContext.getContestId();
        return insertFieldBySchoolAndContest(field);
    }

    @Insert("insert into biz_form_field (field_key, field_label, field_type, required, placeholder, track, sort_order, status, max_length, create_time, school_id, contest_id) " +
            "values (#{fieldKey}, #{fieldLabel}, #{fieldType}, #{required}, #{placeholder}, #{track}, #{sortOrder}, #{status}, #{maxLength}, sysdate(), #{schoolId}, #{contestId})")
    @Options(useGeneratedKeys = true, keyProperty = "fieldId")
    int insertFieldBySchoolAndContest(FormField field);

    default int updateField(FormField field) {
        field.schoolId = SchoolContext.getSchoolId();
        field.contestId = SchoolContext.getContestId();
        return updateFieldBySchoolAndContest(field);
    }

    @Update("update biz_form_field set field_key=#{fieldKey}, field_label=#{fieldLabel}, field_type=#{fieldType}, required=#{required}, " +
            "placeholder=#{placeholder}, track=#{track}, sort_order=#{sortOrder}, status=#{status}, max_length=#{maxLength}, update_time=sysdate() where field_id=#{fieldId} and school_id=#{schoolId} and contest_id=#{contestId}")
    int updateFieldBySchoolAndContest(FormField field);

    default int deleteField(Long id) {
        return deleteFieldByIdAndSchoolAndContest(id, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Delete("delete from biz_form_field where field_id = #{id} and school_id = #{schoolId} and contest_id = #{contestId}")
    int deleteFieldByIdAndSchoolAndContest(@Param("id") Long id, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default List<FormOption> selectOptions(Long fieldId) {
        return selectOptionsBySchoolAndContest(fieldId, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select * from biz_form_option where field_id = #{fieldId} and school_id = #{schoolId} and contest_id = #{contestId} order by sort_order")
    List<FormOption> selectOptionsBySchoolAndContest(@Param("fieldId") Long fieldId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default List<FormOption> selectAllOptions() {
        return selectAllOptionsBySchoolAndContest(SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select * from biz_form_option where school_id = #{schoolId} and contest_id = #{contestId} order by field_id, sort_order")
    List<FormOption> selectAllOptionsBySchoolAndContest(@Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int insertOption(FormOption option) {
        option.schoolId = SchoolContext.getSchoolId();
        option.contestId = SchoolContext.getContestId();
        return insertOptionBySchoolAndContest(option);
    }

    @Insert("insert into biz_form_option (field_id, option_label, option_value, sort_order, school_id, contest_id) values (#{fieldId}, #{optionLabel}, #{optionValue}, #{sortOrder}, #{schoolId}, #{contestId})")
    @Options(useGeneratedKeys = true, keyProperty = "optionId")
    int insertOptionBySchoolAndContest(FormOption option);

    default int updateOption(FormOption option) {
        option.schoolId = SchoolContext.getSchoolId();
        option.contestId = SchoolContext.getContestId();
        return updateOptionBySchoolAndContest(option);
    }

    @Update("update biz_form_option set option_label=#{optionLabel}, option_value=#{optionValue}, sort_order=#{sortOrder} where option_id=#{optionId} and school_id=#{schoolId} and contest_id=#{contestId}")
    int updateOptionBySchoolAndContest(FormOption option);

    default int deleteOption(Long id) {
        return deleteOptionByIdAndSchoolAndContest(id, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Delete("delete from biz_form_option where option_id = #{id} and school_id = #{schoolId} and contest_id = #{contestId}")
    int deleteOptionByIdAndSchoolAndContest(@Param("id") Long id, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int deleteOptionsByField(Long fieldId) {
        return deleteOptionsByFieldAndSchoolAndContest(fieldId, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Delete("delete from biz_form_option where field_id = #{fieldId} and school_id = #{schoolId} and contest_id = #{contestId}")
    int deleteOptionsByFieldAndSchoolAndContest(@Param("fieldId") Long fieldId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);
}