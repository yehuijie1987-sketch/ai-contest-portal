-- ============================================================
-- 大赛门户 · 专家评审模块（原生集成，复刻专家打分系统口径）
-- 复用 sys_user（专家角色）+ biz_project（作品）
-- 评分口径：A赛道5维(20/25/25/20/10) B赛道6维(30/20/20/15/10/5)
--          材料缺失折算百分制 + 扣分项 + 4项一票否决管理员复核
-- ============================================================

-- 1. 评审小组
drop table if exists biz_expert_group;
create table biz_expert_group (
  group_id    bigint(20)   not null auto_increment comment '小组ID',
  group_name  varchar(50)  not null                comment '小组名称',
  create_time datetime                             comment '创建时间',
  primary key (group_id)
) engine=innodb auto_increment=100 comment='专家评审小组';

-- 2. 专家档案（关联 sys_user）
drop table if exists biz_expert;
create table biz_expert (
  expert_id   bigint(20)   not null auto_increment comment '专家ID',
  user_id     bigint(20)   not null                comment '关联系统用户ID',
  real_name   varchar(50)  not null                comment '专家姓名',
  category    varchar(10)  default '校内'          comment '类别(校内/校外)',
  unit        varchar(100) default ''              comment '单位',
  group_id    bigint(20)   default null            comment '所属小组ID',
  create_time datetime                             comment '创建时间',
  primary key (expert_id),
  unique key uk_expert_user (user_id),
  key idx_expert_group (group_id)
) engine=innodb auto_increment=100 comment='评审专家档案';

-- 3. 作品评审扩展字段
alter table biz_project add column review_group_id bigint(20) default null comment '评审小组ID';
alter table biz_project add column review_status varchar(10) default 'normal' comment '评审状态(normal正常/pending待复核/dq取消资格)';
alter table biz_project add column dq_reason varchar(500) default '' comment '取消资格依据';
alter table biz_project add column final_score decimal(5,2) default null comment '评审最终平均分';

-- 4. 专家评分（每专家每作品一条，唯一）
drop table if exists biz_review_score;
create table biz_review_score (
  score_id        bigint(20)   not null auto_increment comment '评分ID',
  project_id      bigint(20)   not null                comment '作品ID',
  expert_id       bigint(20)   not null                comment '专家用户ID',
  subs            text                                 comment '各维度打分明细JSON',
  d1 decimal(5,1) default null, d2 decimal(5,1) default null, d3 decimal(5,1) default null,
  d4 decimal(5,1) default null, d5 decimal(5,1) default null, d6 decimal(5,1) default null,
  total           decimal(5,2) default null            comment '折算总分(百分制)',
  deductions      varchar(200) default ''              comment '扣分项key逗号分隔',
  deduction_total int          default 0               comment '扣分合计',
  redlines        varchar(100) default ''              comment '一票否决项索引逗号分隔',
  redline_note    varchar(2000) default ''             comment '否决依据',
  comment         varchar(4000) default ''             comment '评语',
  create_time     datetime                             comment '首次评分时间',
  update_time     datetime                             comment '最近修改时间',
  primary key (score_id),
  unique key uk_score_project_expert (project_id, expert_id),
  key idx_score_expert (expert_id)
) engine=innodb auto_increment=100 comment='专家评分';

-- 5. 评分修订快照（不可变留痕）
drop table if exists biz_score_revision;
create table biz_score_revision (
  revision_id bigint(20) not null auto_increment comment '修订ID',
  project_id  bigint(20) not null                comment '作品ID',
  expert_id   bigint(20) not null                comment '专家用户ID',
  snapshot    text                                 comment '评分快照JSON',
  create_time datetime                             comment '修订时间',
  primary key (revision_id),
  key idx_rev_project (project_id)
) engine=innodb auto_increment=100 comment='评分修订快照';

-- 6. 专家角色（role_id=3）
insert into sys_role (role_id, role_name, role_key, role_sort, data_scope, menu_check_strictly, dept_check_strictly, status, del_flag, create_by, create_time, remark)
values (3, '评审专家', 'expert', 3, '1', 1, 1, '0', '0', 'admin', sysdate(), '专家评审角色');

-- 7. 评审管理菜单（挂在大赛管理目录下）
set @contestMenuId = (select menu_id from (select menu_id from sys_menu where path='contest' and parent_id=0 limit 1) t);
insert into sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark) values
('评审管理', @contestMenuId, 8, 'review', null, 1, 0, 'M', '0', '0', '', 'peoples', 'admin', sysdate(), '专家评审管理目录');
set @reviewMenuId = last_insert_id();
insert into sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time) values
('专家与分组', @reviewMenuId, 1, 'expert', 'contest/review/expert', 1, 0, 'C', '0', '0', 'contest:review:expert', 'user', 'admin', sysdate()),
('作品分配', @reviewMenuId, 2, 'assign', 'contest/review/assign', 1, 0, 'C', '0', '0', 'contest:review:assign', 'tree', 'admin', sysdate()),
('评审看板', @reviewMenuId, 3, 'board', 'contest/review/board', 1, 0, 'C', '0', '0', 'contest:review:board', 'chart', 'admin', sysdate());
-- 按钮权限
set @expertMenuId = (select menu_id from (select menu_id from sys_menu where perms='contest:review:expert' limit 1) t);
insert into sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time) values
('专家导入', @expertMenuId, 1, '', '', 1, 0, 'F', '0', '0', 'contest:review:import', '#', 'admin', sysdate()),
('自动分组', @expertMenuId, 2, '', '', 1, 0, 'F', '0', '0', 'contest:review:group', '#', 'admin', sysdate()),
('重置密码', @expertMenuId, 3, '', '', 1, 0, 'F', '0', '0', 'contest:review:reset', '#', 'admin', sysdate());
set @assignMenuId = (select menu_id from (select menu_id from sys_menu where perms='contest:review:assign' limit 1) t);
insert into sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time) values
('自动分配', @assignMenuId, 1, '', '', 1, 0, 'F', '0', '0', 'contest:review:doassign', '#', 'admin', sysdate());
set @boardMenuId = (select menu_id from (select menu_id from sys_menu where perms='contest:review:board' limit 1) t);
insert into sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time) values
('否决复核', @boardMenuId, 1, '', '', 1, 0, 'F', '0', '0', 'contest:review:dq', '#', 'admin', sysdate()),
('成绩定稿', @boardMenuId, 2, '', '', 1, 0, 'F', '0', '0', 'contest:review:finalize', '#', 'admin', sysdate());

-- 管理员角色授予评审菜单
insert into sys_role_menu (role_id, menu_id)
select 1, menu_id from sys_menu where perms like 'contest:review%' or menu_id in (@reviewMenuId, @expertMenuId, @assignMenuId, @boardMenuId);