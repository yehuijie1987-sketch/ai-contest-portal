package com.ruoyi.contest.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.*;
import com.ruoyi.contest.domain.ContestConfirm;

public interface RegistrationMapper {
    String EVENT = " from biz_contest_event where school_id=#{school} and contest_id=#{event} and status='0'";

    @Select("select registration_mode" + EVENT + " lock in share mode")
    String mode(@Param("school") Long school, @Param("event") Long event);

    @Select("select coalesce(json_unquote(json_extract(roster_policy,'$.invitation'))='true',0)" + EVENT)
    boolean invitation(@Param("school") Long school,@Param("event") Long event);

    @Select("select coalesce(json_unquote(json_extract(roster_policy,'$.sameCollege'))='true',0)" + EVENT)
    boolean sameCollege(@Param("school") Long school,@Param("event") Long event);

    @Update("update biz_contest_event set registration_mode=#{mode},update_time=sysdate()" +
        " where school_id=#{school} and contest_id=#{event} and status='0'")
    int changeMode(@Param("school") Long school, @Param("event") Long event, @Param("mode") String mode);

    @Select("select s.school_name as schoolName,e.contest_name as contestName,e.team_min as teamMin,e.team_max as teamMax,e.work_max as workMax,e.member_edit as memberEdit,e.registration_mode as mode " +
        "from biz_contest_event e join biz_school s on s.school_id=e.school_id where e.school_id=#{school} and e.contest_id=#{event}")
    Map<String,Object> info(@Param("school") Long school, @Param("event") Long event);

    @Select("select count(distinct case when confirm_status='0' then team_id end) teams,count(*) total,count(case when confirm_status='0' then 1 end) active," +
        "count(case when source='import' then 1 end) imported from biz_contest_confirm " +
        "where school_id=#{school} and contest_id=#{event}")
    Map<String,Object> counts(@Param("school") Long school, @Param("event") Long event);

    @Select("<script>select c.*,t.team_name,t.leader_id,u.user_name,exists(select 1 from biz_roster_activation a where a.user_id=c.user_id and a.school_id=c.school_id and a.contest_id=c.contest_id and u.pwd_update_date is null) as needs_activation," +
        "exists(select 1 from biz_initial_credential i where i.user_id=c.user_id and i.school_id=c.school_id and i.contest_id=c.contest_id and i.password_cipher is not null and u.pwd_update_date is null) as credential_pending," +
        "exists(select 1 from biz_initial_credential i where i.user_id=c.user_id and i.school_id=c.school_id and i.contest_id=c.contest_id and u.pwd_update_date is null) as initial_account from biz_contest_confirm c join biz_team t using(team_id,school_id,contest_id) left join sys_user u on u.user_id=c.user_id " +
        "where c.school_id=#{school} and c.contest_id=#{event} " +
        "<if test='source != null and source != \"\"'> and c.source=#{source}</if>" +
        "<if test='status != null and status != \"\"'> and c.confirm_status=#{status}</if>" +
        "<if test='keyword != null and keyword != \"\"'> and (locate(#{keyword},t.team_name)>0 or locate(#{keyword},c.real_name)>0 or locate(#{keyword},c.student_no)>0 " +
        "or locate(#{keyword},u.user_name)>0 or locate(#{keyword},c.college)>0)</if> order by c.confirm_id desc</script>")
    List<ContestConfirm> list(@Param("school") Long school, @Param("event") Long event,
        @Param("keyword") String keyword, @Param("source") String source, @Param("status") String status);

    @Select("select s.school_code as schoolCode,s.school_name as schoolName,e.contest_code as contestCode,e.contest_name as contestName " +
        "from biz_contest_event e join biz_school s on s.school_id=e.school_id where e.status='0' and s.status='0' and " +
        "(#{superAdmin} or exists(select 1 from biz_school_admin sa where sa.school_id=s.school_id and sa.user_id=#{uid}) " +
        "or exists(select 1 from biz_contest_admin ca where ca.contest_id=e.contest_id and ca.user_id=#{uid})) order by s.school_id,e.contest_id")
    List<Map<String,Object>> events(@Param("uid") Long uid, @Param("superAdmin") boolean superAdmin);

    @Select("<script>select t.team_id as teamId,t.team_name as teamName,c.real_name as leader,c.source,c.confirm_status as status,"+
        "(select count(*) from biz_contest_confirm m where m.team_id=t.team_id) as size,"+
        "(select count(*) from biz_team_invite i where i.team_id=t.team_id) as pending,"+
        "(select count(*) from biz_project p where p.team_id=t.team_id and p.del_flag='0') as works "+
        "from biz_team t join biz_contest_confirm c on c.team_id=t.team_id and c.user_id=t.leader_id "+
        "where t.school_id=#{school} and t.contest_id=#{event} "+
        "<if test='source != null and source.length()>0'> and c.source=#{source}</if>"+
        "<if test='status != null and status.length()>0'> and c.confirm_status=#{status}</if>"+
        "<if test='keyword != null and keyword.length()>0'> and (locate(#{keyword},t.team_name)>0 or locate(#{keyword},c.real_name)>0)</if>"+
        " order by t.team_id desc</script>")
    List<Map<String,Object>> teams(@Param("school") Long school,@Param("event") Long event,@Param("keyword") String keyword,
        @Param("source") String source,@Param("status") String status);

    @Insert("insert into biz_team_import(school_id,contest_id,operator_name,imported,created,failed) values(#{school},#{event},#{operator},#{imported},#{created},#{failed})")
    void logImport(@Param("school") Long school,@Param("event") Long event,@Param("operator") String operator,
        @Param("imported") int imported,@Param("created") int created,@Param("failed") int failed);

    @Select("select operator_name as operatorName,imported,created,failed,import_time as importTime from biz_team_import where school_id=#{school} and contest_id=#{event} order by batch_id desc limit 20")
    List<Map<String,Object>> history(@Param("school") Long school,@Param("event") Long event);

    @Select("select count(*) from biz_team where school_id=#{school} and contest_id=#{event} and team_name=#{title}")
    int existingTeam(@Param("school") Long school,@Param("event") Long event,@Param("title") String title);

    @Select("select role_id from sys_role where role_key='team' and status='0' and del_flag='0'")
    Long studentRole();

    @Select("select count(*) from sys_user where user_name=#{login} and del_flag='0'")
    int accounts(String login);
}
