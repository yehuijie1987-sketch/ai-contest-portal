package com.ruoyi.contest.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.*;
import com.ruoyi.contest.domain.ContestConfirm;

public interface RegistrationMapper {
    String EVENT = " from biz_contest_event where school_id=#{school} and contest_id=#{event} and status='0'";

    @Select("select registration_mode" + EVENT + " lock in share mode")
    String mode(@Param("school") Long school, @Param("event") Long event);

    @Update("update biz_contest_event set registration_mode=#{mode},update_time=sysdate()" +
        " where school_id=#{school} and contest_id=#{event} and status='0'")
    int changeMode(@Param("school") Long school, @Param("event") Long event, @Param("mode") String mode);

    @Select("select s.school_name as schoolName,e.contest_name as contestName,e.registration_mode as mode " +
        "from biz_contest_event e join biz_school s on s.school_id=e.school_id where e.school_id=#{school} and e.contest_id=#{event}")
    Map<String,Object> info(@Param("school") Long school, @Param("event") Long event);

    @Select("select count(*) total,count(case when confirm_status='0' then 1 end) active," +
        "count(case when source='import' then 1 end) imported from biz_contest_confirm " +
        "where school_id=#{school} and contest_id=#{event}")
    Map<String,Object> counts(@Param("school") Long school, @Param("event") Long event);

    @Select("<script>select c.*, u.user_name from biz_contest_confirm c left join sys_user u on u.user_id=c.user_id " +
        "where c.school_id=#{school} and c.contest_id=#{event} " +
        "<if test='source != null and source != \"\"'> and c.source=#{source}</if>" +
        "<if test='status != null and status != \"\"'> and c.confirm_status=#{status}</if>" +
        "<if test='keyword != null and keyword != \"\"'> and (locate(#{keyword},c.real_name)>0 or locate(#{keyword},c.student_no)>0 " +
        "or locate(#{keyword},u.user_name)>0 or locate(#{keyword},c.college)>0)</if> order by c.confirm_id desc</script>")
    List<ContestConfirm> list(@Param("school") Long school, @Param("event") Long event,
        @Param("keyword") String keyword, @Param("source") String source, @Param("status") String status);

    @Select("select s.school_code as schoolCode,s.school_name as schoolName,e.contest_code as contestCode,e.contest_name as contestName " +
        "from biz_contest_event e join biz_school s on s.school_id=e.school_id where e.status='0' and s.status='0' and " +
        "(#{superAdmin} or exists(select 1 from biz_school_admin sa where sa.school_id=s.school_id and sa.user_id=#{uid}) " +
        "or exists(select 1 from biz_contest_admin ca where ca.contest_id=e.contest_id and ca.user_id=#{uid})) order by s.school_id,e.contest_id")
    List<Map<String,Object>> events(@Param("uid") Long uid, @Param("superAdmin") boolean superAdmin);

    @Select("select role_id from sys_role where role_key='team' and status='0' and del_flag='0'")
    Long studentRole();

    @Select("select count(*) from sys_user where user_name=#{login} and del_flag='0'")
    int accounts(String login);
}
