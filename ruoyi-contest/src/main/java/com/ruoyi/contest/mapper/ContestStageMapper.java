package com.ruoyi.contest.mapper;

import java.util.List;
import org.apache.ibatis.annotations.*;
import com.ruoyi.contest.domain.ContestStage;
import com.ruoyi.contest.tenant.SchoolContext;

public interface ContestStageMapper {

    default List<ContestStage> selectActiveList() {
        return selectActiveListBySchoolAndContest(SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select * from biz_contest_stage where school_id = #{schoolId} and contest_id = #{contestId} and status = '0' order by sort_order")
    List<ContestStage> selectActiveListBySchoolAndContest(@Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default List<ContestStage> selectAll() {
        return selectAllBySchoolAndContest(SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select * from biz_contest_stage where school_id = #{schoolId} and contest_id = #{contestId} order by sort_order")
    List<ContestStage> selectAllBySchoolAndContest(@Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default ContestStage selectByCode(String code) {
        return selectByCodeAndSchoolAndContest(code, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select * from biz_contest_stage where stage_code = #{code} and school_id = #{schoolId} and contest_id = #{contestId} and status = '0'")
    ContestStage selectByCodeAndSchoolAndContest(@Param("code") String code, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default ContestStage selectById(Long id) {
        return selectByIdAndSchoolAndContest(id, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select * from biz_contest_stage where stage_id = #{id} and school_id = #{schoolId} and contest_id = #{contestId}")
    ContestStage selectByIdAndSchoolAndContest(@Param("id") Long id, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int insert(ContestStage stage) {
        stage.schoolId = SchoolContext.getSchoolId();
        stage.contestId = SchoolContext.getContestId();
        return insertBySchoolAndContest(stage);
    }

    @Insert("insert into biz_contest_stage (stage_name, stage_code, start_time, end_time, sort_order, status, description, create_by, create_time, school_id, contest_id) " +
            "values (#{stageName}, #{stageCode}, #{startTime}, #{endTime}, #{sortOrder}, #{status}, #{description}, #{createBy}, sysdate(), #{schoolId}, #{contestId})")
    @Options(useGeneratedKeys = true, keyProperty = "stageId")
    int insertBySchoolAndContest(ContestStage stage);

    default int update(ContestStage stage) {
        stage.schoolId = SchoolContext.getSchoolId();
        stage.contestId = SchoolContext.getContestId();
        return updateBySchoolAndContest(stage);
    }

    @Update("update biz_contest_stage set stage_name=#{stageName}, stage_code=#{stageCode}, start_time=#{startTime}, end_time=#{endTime}, " +
            "sort_order=#{sortOrder}, status=#{status}, description=#{description}, update_by=#{updateBy}, update_time=sysdate() where stage_id=#{stageId} and school_id=#{schoolId} and contest_id=#{contestId}")
    int updateBySchoolAndContest(ContestStage stage);

    default int deleteById(Long id) {
        return deleteByIdAndSchoolAndContest(id, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Delete("delete from biz_contest_stage where stage_id = #{id} and school_id = #{schoolId} and contest_id = #{contestId}")
    int deleteByIdAndSchoolAndContest(@Param("id") Long id, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);
}