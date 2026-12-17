package com.ruoyi.contest.mapper;

import java.util.List;
import org.apache.ibatis.annotations.*;
import com.ruoyi.contest.domain.ContestEvent;

public interface ContestEventMapper {
    @Select("select * from biz_contest_event where contest_id=#{id}")
    ContestEvent selectById(Long id);

    @Select("select * from biz_contest_event where school_id=#{schoolId} and contest_code=#{code}")
    ContestEvent selectByCode(@Param("schoolId") Long schoolId, @Param("code") String code);

    @Select("select * from biz_contest_event where school_id=#{schoolId} order by contest_id")
    List<ContestEvent> selectBySchool(Long schoolId);

    @Select("select * from biz_contest_event order by contest_id")
    List<ContestEvent> selectAll();

    @Insert("insert into biz_contest_event (school_id, contest_code, contest_name, status, remark, create_time) values (#{schoolId}, #{contestCode}, #{contestName}, #{status}, #{remark}, sysdate())")
    @Options(useGeneratedKeys = true, keyProperty = "contestId")
    int insert(ContestEvent event);

    @Select("select count(*) from biz_contest_admin where contest_id=#{contestId} and user_id=#{userId}")
    int countAdmin(@Param("contestId") Long contestId, @Param("userId") Long userId);

    @Insert("insert ignore into biz_contest_admin (contest_id, user_id, create_time) values (#{contestId}, #{userId}, sysdate())")
    int insertAdmin(@Param("contestId") Long contestId, @Param("userId") Long userId);

    @Delete("delete from biz_contest_admin where contest_id=#{contestId} and user_id=#{userId}")
    int deleteAdmin(@Param("contestId") Long contestId, @Param("userId") Long userId);

    @Select("select user_id from biz_contest_admin where contest_id=#{contestId}")
    List<Long> selectAdminIds(Long contestId);

    @Select("select (select count(*) from biz_project where contest_id=#{contestId} and del_flag='0') + (select count(*) from biz_contest_stage where contest_id=#{contestId}) + (select count(*) from biz_expert where contest_id=#{contestId}) + (select count(*) from biz_form_field where contest_id=#{contestId}) + (select count(*) from biz_awards_config where contest_id=#{contestId}) + (select count(*) from biz_contest_confirm where contest_id=#{contestId}) + (select count(*) from biz_podcast_material where contest_id=#{contestId})")
    int countRelations(Long contestId);

    @Delete("delete from biz_contest_admin where contest_id=#{contestId}")
    int deleteAdminsByContest(Long contestId);

    @Delete("delete from biz_contest_event where contest_id=#{contestId}")
    int deleteById(Long contestId);
}
