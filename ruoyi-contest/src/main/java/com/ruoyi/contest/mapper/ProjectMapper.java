package com.ruoyi.contest.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.*;
import com.ruoyi.contest.domain.Project;
import com.ruoyi.contest.tenant.SchoolContext;

public interface ProjectMapper {

    String COLS = "team_id,revision,school_id, contest_id, project_id, project_name, share_code, user_id, leader_name, leader_no, team_members, track, direction, teacher_name, " +
            "summary, cover_url, demo_url, work_url, material_url, form_data, status, return_reason, vote_count, favorite_count, view_count, shelf_status, " +
            "submit_time, review_sync_status, review_sync_time, review_group_id, review_status, dq_reason, final_score, del_flag, create_by, create_time, update_by, update_time, remark";

    default List<Project> selectList(Project query) {
        query.schoolId = SchoolContext.getSchoolId();
        query.contestId = SchoolContext.getContestId();
        return selectListBySchool(query, query.schoolId, query.contestId);
    }

    @Select("<script>select " + COLS + " from biz_project where del_flag = '0' and school_id = #{schoolId} and contest_id = #{contestId} " +
            "<if test='query.keyword != null and query.keyword != \"\"'> and (project_name like concat('%', #{query.keyword}, '%') or leader_name like concat('%', #{query.keyword}, '%'))</if> " +
            "<if test='query.track != null and query.track != \"\"'> and track = #{query.track}</if> " +
            "<if test='query.status != null and query.status != \"\"'> and status = #{query.status}</if> " +
            "<if test='query.teamId != null'> and team_id = #{query.teamId}</if> " +
            "<if test='query.userId != null'> and user_id = #{query.userId}</if> " +
            "<if test='query.teacherName != null and query.teacherName != \"\"'> and teacher_name = #{query.teacherName}</if> " +
            "<if test='query.shelfStatus != null and query.shelfStatus != \"\"'> and shelf_status = #{query.shelfStatus}</if> " +
            "<if test='query.plazaFlag != null and query.plazaFlag'> and status in ('submitted','reviewing','shortlisted','awarded') and shelf_status = '1'</if> " +
            "order by <choose><when test='query.orderByVote != null and query.orderByVote'>vote_count desc, project_id desc</when><otherwise>project_id desc</otherwise></choose>" +
            "</script>")
    List<Project> selectListBySchool(@Param("query") Project query, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    @Select("select " + COLS + " from biz_project where project_id=#{id} and school_id=#{schoolId} and contest_id=#{contestId} and del_flag='0' for update")
    Project lockProject(@Param("id") Long id, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default Project selectById(Long id) {
        return selectByIdBySchool(id, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select " + COLS + " from biz_project where project_id = #{id} and school_id = #{schoolId} and contest_id = #{contestId} and del_flag = '0'")
    Project selectByIdBySchool(@Param("id") Long id, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default Project selectByShareCode(String code) {
        return selectByShareCodeBySchool(code, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select " + COLS + " from biz_project where share_code = #{code} and school_id = #{schoolId} and contest_id = #{contestId} and del_flag = '0'")
    Project selectByShareCodeBySchool(@Param("code") String code, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int checkName(String name, Long excludeId) {
        return checkNameBySchool(name, excludeId, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select count(*) from biz_project where project_name = #{name} and school_id = #{schoolId} and contest_id = #{contestId} and del_flag = '0' and project_id != #{excludeId}")
    int checkNameBySchool(@Param("name") String name, @Param("excludeId") Long excludeId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int insert(Project project) {
        project.schoolId = SchoolContext.getSchoolId();
        project.contestId = SchoolContext.getContestId();
        return insertBySchool(project, project.schoolId, project.contestId);
    }

    @Insert("insert into biz_project (team_id,school_id, contest_id, project_name, share_code, user_id, leader_name, leader_no, team_members, track, direction, teacher_name, " +
            "summary, cover_url, demo_url, work_url, material_url, form_data, status, create_by, create_time, remark) " +
            "values (#{project.teamId},#{schoolId}, #{contestId}, #{project.projectName}, #{project.shareCode}, #{project.userId}, #{project.leaderName}, #{project.leaderNo}, #{project.teamMembers}, #{project.track}, #{project.direction}, #{project.teacherName}, " +
            "#{project.summary}, #{project.coverUrl}, #{project.demoUrl}, #{project.workUrl}, #{project.materialUrl}, #{project.formData}, #{project.status}, #{project.createBy}, sysdate(), #{project.remark})")
    @Options(useGeneratedKeys = true, keyProperty = "project.projectId")
    int insertBySchool(@Param("project") Project project, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int update(Project project) {
        project.schoolId = SchoolContext.getSchoolId();
        project.contestId = SchoolContext.getContestId();
        return updateBySchool(project, project.schoolId, project.contestId);
    }

    @Update("<script>update biz_project " +
            "<set>" +
            "<if test='project.projectName != null'>project_name = #{project.projectName},</if>" +
            "<if test='project.teamMembers != null'>team_members = #{project.teamMembers},</if>" +
            "<if test='project.track != null'>track = #{project.track},</if>" +
            "<if test='project.direction != null'>direction = #{project.direction},</if>" +
            "<if test='project.teacherName != null'>teacher_name = #{project.teacherName},</if>" +
            "<if test='project.summary != null'>summary = #{project.summary},</if>" +
            "<if test='project.coverUrl != null'>cover_url = #{project.coverUrl},</if>" +
            "<if test='project.demoUrl != null'>demo_url = #{project.demoUrl},</if>" +
            "<if test='project.workUrl != null'>work_url = #{project.workUrl},</if>" +
            "<if test='project.materialUrl != null'>material_url = #{project.materialUrl},</if>" +
            "<if test='project.formData != null'>form_data = #{project.formData},</if>" +
            "<if test='project.status != null'>status = #{project.status},</if>" +
            "<if test='project.shelfStatus != null'>shelf_status = #{project.shelfStatus},</if>" +
            "<if test='project.submitTime != null'>submit_time = #{project.submitTime},</if>" +
            "<if test='project.reviewSyncStatus != null'>review_sync_status = #{project.reviewSyncStatus},</if>" +
            "<if test='project.reviewSyncTime != null'>review_sync_time = #{project.reviewSyncTime},</if>" +
            "<if test='project.voteCount != null'>vote_count = #{project.voteCount},</if>" +
            "<if test='project.favoriteCount != null'>favorite_count = #{project.favoriteCount},</if>" +
            "<if test='project.remark != null'>remark = #{project.remark},</if>" +
            "revision=revision+1, update_by = #{project.updateBy}, update_time = sysdate()" +
            "</set> where project_id = #{project.projectId} and school_id = #{schoolId} and contest_id = #{contestId} and del_flag='0' <if test='project.revision != null'>and revision=#{project.revision}</if></script>")
    int updateBySchool(@Param("project") Project project, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int markSubmitted(Project project) {
        return markSubmittedBySchool(project, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Update("update biz_project set status='submitted', submit_time=sysdate(), return_reason=null, " +
            "revision=revision+1, update_by=#{project.updateBy}, update_time=sysdate() " +
            "where project_id=#{project.projectId} and school_id=#{schoolId} and contest_id=#{contestId} " +
            "and del_flag='0' and revision=#{project.revision} and status in ('draft','returned')")
    int markSubmittedBySchool(@Param("project") Project project, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int withdraw(Long projectId, Integer revision, String updateBy) {
        return withdrawBySchool(projectId, revision, updateBy, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Update("update biz_project set status='draft', submit_time=null, return_reason=null, " +
            "review_sync_status='0', review_sync_time=null, revision=revision+1, update_by=#{updateBy}, update_time=sysdate() " +
            "where project_id=#{projectId} and school_id=#{schoolId} and contest_id=#{contestId} and del_flag='0' " +
            "and revision=#{revision} and status='submitted' and review_group_id is null and final_score is null " +
            "and not exists (select 1 from biz_review_score s where s.project_id=biz_project.project_id " +
            "and s.school_id=#{schoolId} and s.contest_id=#{contestId} and s.total is not null)")
    int withdrawBySchool(@Param("projectId") Long projectId, @Param("revision") Integer revision,
            @Param("updateBy") String updateBy, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int returnForModification(Long projectId, Integer revision, String reason, String updateBy) {
        return returnForModificationBySchool(projectId, revision, reason, updateBy, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Update("update biz_project set status='returned', return_reason=#{reason}, " +
            "review_status='normal', dq_reason='', review_sync_status='0', review_sync_time=null, " +
            "revision=revision+1, update_by=#{updateBy}, update_time=sysdate() " +
            "where project_id=#{projectId} and school_id=#{schoolId} and contest_id=#{contestId} and del_flag='0' " +
            "and revision=#{revision} and status in ('submitted','reviewing') and final_score is null")
    int returnForModificationBySchool(@Param("projectId") Long projectId, @Param("revision") Integer revision,
            @Param("reason") String reason, @Param("updateBy") String updateBy,
            @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int softDelete(Long id) {
        return softDeleteBySchool(id, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Update("update biz_project set del_flag = '2' where project_id = #{id} and school_id = #{schoolId} and contest_id = #{contestId}")
    int softDeleteBySchool(@Param("id") Long id, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int incrView(Long id) {
        return incrViewBySchool(id, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Update("update biz_project set view_count = view_count + 1 where project_id = #{id} and school_id = #{schoolId} and contest_id = #{contestId}")
    int incrViewBySchool(@Param("id") Long id, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int addFavoriteCount(Long id, int delta) {
        return addFavoriteCountBySchool(id, delta, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Update("update biz_project set favorite_count = favorite_count + #{delta} where project_id = #{id} and school_id = #{schoolId} and contest_id = #{contestId}")
    int addFavoriteCountBySchool(@Param("id") Long id, @Param("delta") int delta, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default Map<String, Object> selectStats() {
        return selectStatsBySchool(SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select count(*) total, sum(status='submitted') submitted, sum(status='shortlisted') shortlisted, sum(status='awarded') awarded from biz_project where del_flag='0' and school_id=#{schoolId} and contest_id=#{contestId}")
    Map<String, Object> selectStatsBySchool(@Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default List<Map<String, Object>> selectVoteCounts() {
        return selectVoteCountsBySchool(SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select project_id, vote_count from biz_project where del_flag='0' and school_id=#{schoolId} and contest_id=#{contestId} and status in ('submitted','reviewing','shortlisted','awarded')")
    List<Map<String, Object>> selectVoteCountsBySchool(@Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int updateVoteCount(Long id, long count) {
        return updateVoteCountBySchool(id, count, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Update("update biz_project set vote_count = #{count} where project_id = #{id} and school_id = #{schoolId} and contest_id = #{contestId}")
    int updateVoteCountBySchool(@Param("id") Long id, @Param("count") long count, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default List<Project> selectByIds(List<Long> ids) {
        return selectByIdsBySchool(ids, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("<script>select " + COLS + " from biz_project where del_flag='0' and school_id=#{schoolId} and contest_id=#{contestId} and project_id in " +
            "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach></script>")
    List<Project> selectByIdsBySchool(@Param("ids") List<Long> ids, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    // ===== 评审模块 =====
    /** 评审池：已提交及之后状态的作品（供分配/打分） */
    default List<Project> selectReviewPool() {
        return selectReviewPoolBySchool(SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select " + COLS + " from biz_project where del_flag='0' and school_id=#{schoolId} and contest_id=#{contestId} and status in ('submitted','reviewing','shortlisted','awarded') order by track, project_id")
    List<Project> selectReviewPoolBySchool(@Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    /** 某专家评审组内待评作品 */
    default List<Project> selectByReviewGroup(Long groupId) {
        return selectByReviewGroupBySchool(groupId, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select " + COLS + " from biz_project where del_flag='0' and school_id=#{schoolId} and contest_id=#{contestId} and review_group_id=#{groupId} and review_status!='dq' and status in ('submitted','reviewing','shortlisted','awarded') order by track, project_id")
    List<Project> selectByReviewGroupBySchool(@Param("groupId") Long groupId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    /** 引用某评审组的作品数（含各状态，供删组前校验） */
    default int countByReviewGroup(Long groupId) {
        return countByReviewGroupBySchool(groupId, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Select("select count(*) from biz_project where del_flag='0' and school_id=#{schoolId} and contest_id=#{contestId} and review_group_id=#{groupId}")
    int countByReviewGroupBySchool(@Param("groupId") Long groupId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int updateReviewGroup(Long projectId, Long groupId) {
        return updateReviewGroupBySchool(projectId, groupId, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Update("update biz_project set review_group_id=#{groupId} where project_id=#{projectId} and school_id=#{schoolId} and contest_id=#{contestId}")
    int updateReviewGroupBySchool(@Param("projectId") Long projectId, @Param("groupId") Long groupId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int batchUpdateReviewGroup(List<Long> ids, Long groupId) {
        return batchUpdateReviewGroupBySchool(ids, groupId, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Update("<script>update biz_project set review_group_id=#{groupId} where school_id=#{schoolId} and contest_id=#{contestId} and project_id in <foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach></script>")
    int batchUpdateReviewGroupBySchool(@Param("ids") List<Long> ids, @Param("groupId") Long groupId, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int updateReviewStatus(Long projectId, String reviewStatus, String dqReason) {
        return updateReviewStatusBySchool(projectId, reviewStatus, dqReason, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Update("update biz_project set review_status=#{reviewStatus}, dq_reason=#{dqReason} where project_id=#{projectId} and school_id=#{schoolId} and contest_id=#{contestId}")
    int updateReviewStatusBySchool(@Param("projectId") Long projectId, @Param("reviewStatus") String reviewStatus, @Param("dqReason") String dqReason, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int clearReviewGroups() {
        return clearReviewGroupsBySchool(SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Update("update biz_project set review_group_id=null where school_id=#{schoolId} and contest_id=#{contestId} and status in ('submitted','reviewing','shortlisted','awarded')")
    int clearReviewGroupsBySchool(@Param("schoolId") Long schoolId, @Param("contestId") Long contestId);

    default int updateFinalScore(Long projectId, java.math.BigDecimal finalScore) {
        return updateFinalScoreBySchool(projectId, finalScore, SchoolContext.getSchoolId(), SchoolContext.getContestId());
    }

    @Update("update biz_project set final_score=#{finalScore} where project_id=#{projectId} and school_id=#{schoolId} and contest_id=#{contestId}")
    int updateFinalScoreBySchool(@Param("projectId") Long projectId, @Param("finalScore") java.math.BigDecimal finalScore, @Param("schoolId") Long schoolId, @Param("contestId") Long contestId);
}
