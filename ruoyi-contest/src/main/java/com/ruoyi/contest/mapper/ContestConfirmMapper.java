package com.ruoyi.contest.mapper;

import org.apache.ibatis.annotations.*;
import com.ruoyi.contest.domain.ContestConfirm;
import com.ruoyi.contest.tenant.SchoolContext;

public interface ContestConfirmMapper {

    default ContestConfirm selectByUserId(Long userId) {
        return selectByUserIdAndSchoolAndContest(userId, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select c.*,t.team_name,t.leader_id from biz_contest_confirm c left join biz_team t using(team_id,school_id,contest_id) where user_id = #{userId} and school_id = #{schoolId} and contest_id = #{contestId}")
    ContestConfirm selectByUserIdAndSchoolAndContest(@Param("userId") Long userId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default ContestConfirm selectByStudentNo(String studentNo) {
        return selectByStudentNoAndSchoolAndContest(studentNo, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select * from biz_contest_confirm where student_no = #{studentNo} and school_id = #{schoolId} and contest_id = #{contestId}")
    ContestConfirm selectByStudentNoAndSchoolAndContest(@Param("studentNo") String studentNo, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int insert(ContestConfirm confirm) {
        confirm.schoolId = SchoolContext.getSchoolId();
        confirm.contestId = SchoolContext.getContestId();
        return insertBySchoolAndContest(confirm);
    }

    @Insert("insert into biz_contest_confirm (team_id,user_id, real_name, student_no, college, phone, confirm_status, confirm_time, source, school_id, contest_id) " +
            "values (#{teamId},#{userId}, #{realName}, #{studentNo}, #{college}, #{phone}, '0', sysdate(), #{source}, #{schoolId}, #{contestId})")
    @Options(useGeneratedKeys = true, keyProperty = "confirmId")
    int insertBySchoolAndContest(ContestConfirm confirm);

    @Update("update biz_contest_confirm set college=#{college},phone=#{phone} where confirm_id=#{confirmId} and user_id=#{userId} and school_id=#{schoolId} and contest_id=#{contestId} and confirm_status='0'")
    int updateContact(ContestConfirm entry);

    default int update(ContestConfirm confirm) {
        confirm.schoolId = SchoolContext.getSchoolId();
        confirm.contestId = SchoolContext.getContestId();
        return updateBySchoolAndContest(confirm);
    }

    @Update("update biz_contest_confirm set real_name=#{realName}, student_no=#{studentNo}, college=#{college}, phone=#{phone}, " +
            "confirm_status=#{confirmStatus}, confirm_time=#{confirmTime}, quit_time=#{quitTime} where user_id=#{userId} and school_id=#{schoolId} and contest_id=#{contestId}")
    int updateBySchoolAndContest(ContestConfirm confirm);

    default int deleteByUser(Long userId) { return deleteByUserAndSchoolAndContest(userId, SchoolContext.getSchoolId(), SchoolContext.getContestId()); }

    @Delete("delete from biz_contest_confirm where user_id=#{userId} and school_id=#{schoolId} and contest_id=#{contestId}")
    int deleteByUserAndSchoolAndContest(@Param("userId") Long userId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);
}