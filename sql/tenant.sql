-- 学校多租户隔离：默认学校ID 1，兼容既有单校数据
create table if not exists biz_school (
  school_id bigint(20) not null auto_increment comment '学校ID',
  school_code varchar(32) not null comment '学校编码(域名首段/请求头)',
  school_name varchar(128) not null comment '学校名称',
  status char(1) default '0' comment '状态(0正常 1停用)',
  remark varchar(500) default '' comment '备注',
  create_time datetime, update_time datetime,
  primary key (school_id), unique key uk_school_code (school_code)
) engine=innodb comment='学校租户表';

create table if not exists biz_school_admin (
  id bigint(20) not null auto_increment,
  school_id bigint(20) not null,
  user_id bigint(20) not null,
  create_time datetime,
  primary key (id), unique key uk_school_admin (school_id, user_id)
) engine=innodb comment='学校赛事管理员授权表';

insert ignore into biz_school (school_id, school_code, school_name, status, remark, create_time)
values (1, 'default', '默认学校', '0', '既有单校数据默认租户', sysdate());

-- 赛事表与赛事管理员授权
create table if not exists biz_contest_event (
  contest_id bigint(20) not null auto_increment comment '赛事ID',
  school_id bigint(20) not null comment '所属学校ID',
  contest_code varchar(32) not null comment '赛事编码',
  contest_name varchar(128) not null comment '赛事名称',
  status char(1) default '0' comment '状态(0正常 1停用)',
  remark varchar(500) default '' comment '备注',
  create_time datetime, update_time datetime,
  primary key (contest_id), unique key uk_contest_school_code (school_id, contest_code)
) engine=innodb comment='学校下属赛事表';

create table if not exists biz_contest_admin (
  id bigint(20) not null auto_increment,
  contest_id bigint(20) not null,
  user_id bigint(20) not null,
  create_time datetime,
  primary key (id), unique key uk_contest_admin (contest_id, user_id)
) engine=innodb comment='赛事管理员授权表';

insert ignore into biz_contest_event (contest_id, school_id, contest_code, contest_name, status, remark, create_time)
values (1, 1, 'default', '默认赛事', '0', '既有单校单赛事默认数据', sysdate());

-- 业务表增加学校ID并回填默认学校
alter table biz_contest_stage add column school_id bigint(20) not null default 1 comment '学校ID', add key idx_stage_school (school_id);
alter table biz_contest_confirm add column school_id bigint(20) not null default 1 comment '学校ID', add key idx_confirm_school (school_id);
alter table biz_project add column school_id bigint(20) not null default 1 comment '学校ID', add key idx_project_school (school_id, status, track);
alter table biz_project_material add column school_id bigint(20) not null default 1 comment '学校ID', add key idx_material_school (school_id);
alter table biz_project_log add column school_id bigint(20) not null default 1 comment '学校ID', add key idx_plog_school (school_id);
alter table biz_vote add column school_id bigint(20) not null default 1 comment '学校ID', add key idx_vote_school (school_id, status);
alter table biz_favorite add column school_id bigint(20) not null default 1 comment '学校ID', add key idx_fav_school (school_id);
alter table biz_podcast_material add column school_id bigint(20) not null default 1 comment '学校ID', add key idx_podcast_school (school_id);
alter table biz_awards_config add column school_id bigint(20) not null default 1 comment '学校ID', add key idx_award_school (school_id);
alter table biz_award_result add column school_id bigint(20) not null default 1 comment '学校ID', add key idx_result_school (school_id);
alter table biz_form_field add column school_id bigint(20) not null default 1 comment '学校ID', add key idx_field_school (school_id);
alter table biz_form_option add column school_id bigint(20) not null default 1 comment '学校ID', add key idx_option_school (school_id);
alter table biz_podcast_favorite add column school_id bigint(20) not null default 1 comment '学校ID', add key idx_podfav_school (school_id);
alter table biz_expert_group add column school_id bigint(20) not null default 1 comment '学校ID', add key idx_group_school (school_id);
alter table biz_expert add column school_id bigint(20) not null default 1 comment '学校ID', add key idx_expert_school (school_id);
alter table biz_review_score add column school_id bigint(20) not null default 1 comment '学校ID', add key idx_score_school (school_id);
alter table biz_score_revision add column school_id bigint(20) not null default 1 comment '学校ID', add key idx_revision_school (school_id);

-- 业务表增加赛事ID并回填默认赛事
alter table biz_contest_stage add column contest_id bigint(20) not null default 1 comment '赛事ID', add key idx_stage_contest (contest_id);
alter table biz_contest_confirm add column contest_id bigint(20) not null default 1 comment '赛事ID', add key idx_confirm_contest (contest_id);
alter table biz_project add column contest_id bigint(20) not null default 1 comment '赛事ID', add key idx_project_contest (contest_id, status, track);
alter table biz_project_material add column contest_id bigint(20) not null default 1 comment '赛事ID', add key idx_material_contest (contest_id);
alter table biz_project_log add column contest_id bigint(20) not null default 1 comment '赛事ID', add key idx_plog_contest (contest_id);
alter table biz_vote add column contest_id bigint(20) not null default 1 comment '赛事ID', add key idx_vote_contest (contest_id, status);
alter table biz_favorite add column contest_id bigint(20) not null default 1 comment '赛事ID', add key idx_fav_contest (contest_id);
alter table biz_podcast_material add column contest_id bigint(20) not null default 1 comment '赛事ID', add key idx_podcast_contest (contest_id);
alter table biz_awards_config add column contest_id bigint(20) not null default 1 comment '赛事ID', add key idx_award_contest (contest_id);
alter table biz_award_result add column contest_id bigint(20) not null default 1 comment '赛事ID', add key idx_result_contest (contest_id);
alter table biz_form_field add column contest_id bigint(20) not null default 1 comment '赛事ID', add key idx_field_contest (contest_id);
alter table biz_form_option add column contest_id bigint(20) not null default 1 comment '赛事ID', add key idx_option_contest (contest_id);
alter table biz_podcast_favorite add column contest_id bigint(20) not null default 1 comment '赛事ID', add key idx_podfav_contest (contest_id);
alter table biz_expert_group add column contest_id bigint(20) not null default 1 comment '赛事ID', add key idx_group_contest (contest_id);
alter table biz_expert add column contest_id bigint(20) not null default 1 comment '赛事ID', add key idx_expert_contest (contest_id);
alter table biz_review_score add column contest_id bigint(20) not null default 1 comment '赛事ID', add key idx_score_contest (contest_id);
alter table biz_score_revision add column contest_id bigint(20) not null default 1 comment '赛事ID', add key idx_revision_contest (contest_id);

-- 唯一约束调整为学校内唯一
alter table biz_contest_stage drop index uk_stage_code, add unique key uk_stage_school_code (contest_id, stage_code);
alter table biz_contest_confirm drop index uk_confirm_user, add unique key uk_confirm_school_user (contest_id, user_id);
alter table biz_contest_confirm drop index uk_confirm_student_no, add unique key uk_confirm_school_student (contest_id, student_no);
alter table biz_project drop index uk_share_code, add unique key uk_project_school_share (contest_id, share_code);
alter table biz_form_field drop index uk_field_key, add unique key uk_field_school_key (contest_id, field_key);
alter table biz_expert drop index uk_expert_user, add unique key uk_expert_school_user (contest_id, user_id);
