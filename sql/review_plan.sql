-- 在 tenant、team 之后执行一次。历史 A/B 使用版本 0。
create table biz_review_plan (
 id bigint primary key auto_increment, school_id bigint not null, contest_id bigint not null,
 track char(1) not null, version int not null, config mediumtext not null,
 created_by varchar(64) not null, created_at datetime not null default current_timestamp,
 unique key uk_version(school_id,contest_id,track,version)
) engine=InnoDB default charset=utf8mb4;
create table biz_review_template (
 id bigint primary key auto_increment, school_id bigint not null, title varchar(80) not null,
 config mediumtext not null, unique key uk_title(school_id,title)
) engine=InnoDB default charset=utf8mb4;
alter table biz_review_score add plan_version int not null default 0, add expert_weight int not null default 1,
 modify d1 decimal(5,2), modify d2 decimal(5,2), modify d3 decimal(5,2),
 modify d4 decimal(5,2), modify d5 decimal(5,2), modify d6 decimal(5,2);
create table biz_review_decision (
 id bigint primary key auto_increment, school_id bigint not null, contest_id bigint not null,
 project_id bigint not null, action varchar(20) not null, operator_name varchar(64) not null,
 detail text not null, created_at datetime not null default current_timestamp,
 key idx_decision(school_id,contest_id,project_id)
) engine=InnoDB default charset=utf8mb4;
set @parent=(select parent_id from sys_menu where perms='contest:review:board' limit 1);
insert into sys_menu(menu_name,parent_id,order_num,path,component,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time)
values ('评审方案管理',@parent,0,'plan','contest/review/plan',1,0,'C','0','0','contest:review:plan','edit','admin',now());
set @plan=last_insert_id();
insert into sys_role_menu(role_id,menu_id) values (1,@plan),(4,@plan);
-- 已开评的赛道保留旧版计分。未开评赛事直接提供推荐规则。
insert into biz_review_plan(school_id,contest_id,track,version,config,created_by)
select distinct p.school_id,p.contest_id,p.track,0,'legacy','migration' from biz_project p
where p.final_score is not null or exists(select 1 from biz_review_score s where s.project_id=p.project_id);
