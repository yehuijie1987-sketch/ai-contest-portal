-- ----------------------------
-- 高校 AI 创新大赛门户 业务表（contest-portal）
-- 基于 RuoYi-Vue 3.9.2 (springboot3)，在 ry_*.sql / quartz.sql 之后执行
-- ----------------------------

-- 1. 赛程阶段
drop table if exists biz_contest_stage;
create table biz_contest_stage (
  stage_id      bigint(20)   not null auto_increment comment '阶段ID',
  stage_name    varchar(64)  not null                comment '阶段名称',
  stage_code    varchar(32)  not null                comment '阶段编码(register/submit/vote/review/publicity)',
  start_time    datetime                             comment '开始时间',
  end_time      datetime                             comment '结束时间',
  sort_order    int(4)       default 0               comment '显示顺序',
  status        char(1)      default '0'             comment '状态(0正常 1停用)',
  description   varchar(500) default ''              comment '阶段说明',
  create_by     varchar(64)  default ''              comment '创建者',
  create_time   datetime                             comment '创建时间',
  update_by     varchar(64)  default ''              comment '更新者',
  update_time   datetime                             comment '更新时间',
  primary key (stage_id),
  unique key uk_stage_code (stage_code)
) engine=innodb auto_increment=100 comment='赛程阶段表';

-- 2. 参赛确认
drop table if exists biz_contest_confirm;
create table biz_contest_confirm (
  confirm_id    bigint(20)   not null auto_increment comment '确认ID',
  user_id       bigint(20)   not null                comment '用户ID',
  real_name     varchar(64)  default ''              comment '真实姓名',
  student_no    varchar(32)  default ''              comment '学号/工号',
  college       varchar(128) default ''              comment '学院',
  phone         varchar(20)  default ''              comment '手机号',
  confirm_status char(1)     default '0'             comment '状态(0已确认 1已退赛)',
  confirm_time  datetime                             comment '确认时间',
  quit_time     datetime                             comment '退赛时间',
  primary key (confirm_id),
  unique key uk_confirm_user (user_id),
  unique key uk_confirm_student_no (student_no)
) engine=innodb auto_increment=100 comment='参赛确认表';

-- 3. 作品（核心表，含评审系统打通字段）
drop table if exists biz_project;
create table biz_project (
  project_id    bigint(20)   not null auto_increment comment '作品ID',
  project_name  varchar(128) not null                comment '作品名称',
  share_code    varchar(16)  not null                comment '分享码',
  user_id       bigint(20)   not null                comment '负责人用户ID(组长)',
  leader_name   varchar(64)  default ''              comment '组长姓名',
  leader_no     varchar(32)  default ''              comment '组长学号',
  team_members  varchar(1000) default ''             comment '团队成员(JSON数组:姓名/学号/分工)',
  track         char(1)      default 'A'             comment '赛道(A/B)',
  direction     varchar(64)  default ''              comment '作品方向(评审聚类用)',
  teacher_name  varchar(64)  default ''              comment '任课老师(A赛道自动匹配评审用)',
  summary       varchar(2000) default ''             comment '作品简介',
  cover_url     varchar(500) default ''              comment '封面图URL',
  demo_url      varchar(500) default ''              comment '演示地址/作品链接',
  material_url  varchar(500) default ''              comment '过程材料链接',
  form_data     text                                 comment '动态表单数据(JSON)',
  status        varchar(20)  default 'draft'         comment '状态(draft草稿 submitted已提交 reviewing评审中 shortlisted入围 awarded获奖 rejected未入围)',
  vote_count    int(11)      default 0               comment '投票数(冗余,Redis为准)',
  favorite_count int(11)     default 0               comment '收藏数(冗余)',
  view_count    int(11)      default 0               comment '浏览数',
  shelf_status  char(1)      default '1'             comment '广场上架(0下架 1上架)',
  submit_time   datetime                             comment '提交时间',
  review_sync_status char(1) default '0'             comment '评审同步(0未同步 1已同步 2失败)',
  review_sync_time datetime                          comment '评审同步时间',
  del_flag      char(1)      default '0'             comment '删除标志(0存在 2删除)',
  create_by     varchar(64)  default ''              comment '创建者',
  create_time   datetime                             comment '创建时间',
  update_by     varchar(64)  default ''              comment '更新者',
  update_time   datetime                             comment '更新时间',
  remark        varchar(500) default ''              comment '备注',
  primary key (project_id),
  unique key uk_share_code (share_code),
  key idx_project_user (user_id),
  key idx_project_status (status, track),
  key idx_project_teacher (teacher_name)
) engine=innodb auto_increment=100 comment='参赛作品表';

-- 4. 作品过程材料
drop table if exists biz_project_material;
create table biz_project_material (
  material_id   bigint(20)   not null auto_increment comment '材料ID',
  project_id    bigint(20)   not null                comment '作品ID',
  material_name varchar(128) default ''              comment '材料名称',
  file_url      varchar(500) not null                comment '文件URL',
  file_type     varchar(32)  default ''              comment '文件类型',
  sort_order    int(4)       default 0               comment '顺序',
  create_time   datetime                             comment '上传时间',
  primary key (material_id),
  key idx_material_project (project_id)
) engine=innodb auto_increment=100 comment='作品过程材料表';

-- 5. 作品操作日志
drop table if exists biz_project_log;
create table biz_project_log (
  log_id        bigint(20)   not null auto_increment comment '日志ID',
  project_id    bigint(20)   not null                comment '作品ID',
  oper_user_id  bigint(20)                           comment '操作人ID',
  oper_name     varchar(64)  default ''              comment '操作人',
  action        varchar(32)  not null                comment '动作(create/update/submit/shelf/sync等)',
  detail        varchar(1000) default ''             comment '详情',
  oper_time     datetime                             comment '操作时间',
  primary key (log_id),
  key idx_plog_project (project_id)
) engine=innodb auto_increment=100 comment='作品操作日志表';

-- 6. 投票明细（Redis计数异步落库）
drop table if exists biz_vote;
create table biz_vote (
  vote_id       bigint(20)   not null auto_increment comment '投票ID',
  project_id    bigint(20)   not null                comment '作品ID',
  user_id       bigint(20)   not null                comment '投票人ID',
  status        char(1)      default '0'             comment '状态(0有效 1已撤回)',
  ip            varchar(64)  default ''              comment '投票IP',
  device_id     varchar(128) default ''              comment '设备指纹',
  vote_time     datetime                             comment '投票时间',
  revoke_time   datetime                             comment '撤回时间',
  primary key (vote_id),
  unique key uk_vote_user_project (user_id, project_id),
  key idx_vote_project (project_id, status)
) engine=innodb auto_increment=100 comment='投票明细表';

-- 7. 收藏
drop table if exists biz_favorite;
create table biz_favorite (
  favorite_id   bigint(20)   not null auto_increment comment '收藏ID',
  project_id    bigint(20)   not null                comment '作品ID',
  user_id       bigint(20)   not null                comment '用户ID',
  create_time   datetime                             comment '收藏时间',
  primary key (favorite_id),
  unique key uk_fav_user_project (user_id, project_id),
  key idx_fav_project (project_id)
) engine=innodb auto_increment=100 comment='作品收藏表';

-- 8. 播客材料
drop table if exists biz_podcast_material;
create table biz_podcast_material (
  podcast_id    bigint(20)   not null auto_increment comment '播客ID',
  title         varchar(128) not null                comment '标题',
  description   varchar(1000) default ''             comment '简介',
  audio_url     varchar(500) not null                comment '音频URL',
  cover_url     varchar(500) default ''              comment '封面URL',
  duration      int(11)      default 0               comment '时长(秒)',
  play_count    int(11)      default 0               comment '播放数',
  favorite_count int(11)     default 0               comment '收藏数',
  publish_status char(1)     default '0'             comment '发布状态(0草稿 1已发布)',
  publish_time  datetime                             comment '发布时间',
  sort_order    int(4)       default 0               comment '顺序',
  create_by     varchar(64)  default ''              comment '创建者',
  create_time   datetime                             comment '创建时间',
  update_by     varchar(64)  default ''              comment '更新者',
  update_time   datetime                             comment '更新时间',
  primary key (podcast_id)
) engine=innodb auto_increment=100 comment='播客材料表';

-- 9. 奖项配置
drop table if exists biz_awards_config;
create table biz_awards_config (
  award_id      bigint(20)   not null auto_increment comment '奖项ID',
  award_name    varchar(64)  not null                comment '奖项名称',
  award_level   varchar(32)  default ''              comment '等级(special/first/second/third/excellent)',
  track         varchar(4)   default 'A'             comment '赛道(A/B/ALL)',
  quota         int(11)      default 0               comment '名额(0不限)',
  description   varchar(500) default ''              comment '说明',
  sort_order    int(4)       default 0               comment '顺序',
  status        char(1)      default '0'             comment '状态(0正常 1停用)',
  create_time   datetime                             comment '创建时间',
  update_time   datetime                             comment '更新时间',
  primary key (award_id)
) engine=innodb auto_increment=100 comment='奖项配置表';

-- 10. 获奖结果（公示）
drop table if exists biz_award_result;
create table biz_award_result (
  result_id     bigint(20)   not null auto_increment comment '结果ID',
  project_id    bigint(20)   not null                comment '作品ID',
  award_id      bigint(20)   not null                comment '奖项ID',
  final_score   decimal(6,2)                         comment '最终成绩(评审系统二轮分)',
  rank_no       int(11)      default 0               comment '名次',
  publicity_status char(1)   default '0'             comment '公示状态(0待公示 1公示中 2已结束)',
  create_time   datetime                             comment '创建时间',
  update_time   datetime                             comment '更新时间',
  primary key (result_id),
  unique key uk_result_project (project_id),
  key idx_result_award (award_id)
) engine=innodb auto_increment=100 comment='获奖结果表';

-- 11. 动态表单字段
drop table if exists biz_form_field;
create table biz_form_field (
  field_id      bigint(20)   not null auto_increment comment '字段ID',
  field_key     varchar(64)  not null                comment '字段键',
  field_label   varchar(64)  not null                comment '字段名称',
  field_type    varchar(32)  not null                comment '类型(text/textarea/number/select/radio/checkbox/file/url)',
  required      char(1)      default '0'             comment '必填(0否 1是)',
  placeholder   varchar(200) default ''              comment '占位提示',
  track         varchar(4)   default 'ALL'           comment '适用赛道(A/B/ALL)',
  sort_order    int(4)       default 0               comment '顺序',
  status        char(1)      default '0'             comment '状态(0启用 1停用)',
  max_length    int(8)       default null            comment '字数上限(null不限)',
  create_time   datetime                             comment '创建时间',
  update_time   datetime                             comment '更新时间',
  primary key (field_id),
  unique key uk_field_key (field_key)
) engine=innodb auto_increment=100 comment='动态表单字段表';

-- 12. 动态表单选项
drop table if exists biz_form_option;
create table biz_form_option (
  option_id     bigint(20)   not null auto_increment comment '选项ID',
  field_id      bigint(20)   not null                comment '字段ID',
  option_label  varchar(128) not null                comment '选项文本',
  option_value  varchar(128) not null                comment '选项值',
  sort_order    int(4)       default 0               comment '顺序',
  primary key (option_id),
  key idx_option_field (field_id)
) engine=innodb auto_increment=100 comment='动态表单选项表';

-- 13. 播客收藏
drop table if exists biz_podcast_favorite;
create table biz_podcast_favorite (
  id            bigint(20)   not null auto_increment comment 'ID',
  podcast_id    bigint(20)   not null                comment '播客ID',
  user_id       bigint(20)   not null                comment '用户ID',
  create_time   datetime                             comment '收藏时间',
  primary key (id),
  unique key uk_podfav (user_id, podcast_id),
  key idx_podfav_podcast (podcast_id)
) engine=innodb auto_increment=100 comment='播客收藏表';

-- ----------------------------
-- 初始数据
-- ----------------------------
insert into biz_contest_stage (stage_name, stage_code, start_time, end_time, sort_order, description, create_time) values
('报名确认', 'register',  '2026-11-01 00:00:00', '2026-12-01 23:59:59', 1, '确认参赛信息，填写学号学院', sysdate()),
('作品投稿', 'submit',    '2026-11-15 00:00:00', '2026-12-20 23:59:59', 2, '填写动态表单并上传作品材料', sysdate()),
('大众投票', 'vote',      '2026-12-21 00:00:00', '2026-12-31 23:59:59', 3, '每人每作品限投一票，可撤回', sysdate()),
('专家评审', 'review',    '2027-01-01 00:00:00', '2027-01-15 23:59:59', 4, '任课老师初评+专家盲评', sysdate()),
('成绩公示', 'publicity', '2027-01-16 00:00:00', '2027-01-31 23:59:59', 5, '获奖结果公示', sysdate());

insert into biz_form_field (field_key, field_label, field_type, required, placeholder, track, sort_order, create_time) values
('work_type',    '作品类型',   'select',   '1', '请选择作品类型', 'ALL', 1, sysdate()),
('ai_tools',     '使用的AI工具', 'checkbox', '1', '可多选',        'ALL', 2, sysdate()),
('innovation',   '创新点说明', 'textarea', '1', '简述作品创新点（500字以内）', 'ALL', 3, sysdate()),
('demo_video',   '演示视频链接', 'url',     '0', '选填，B站/网盘等公开链接', 'ALL', 4, sysdate());

update biz_form_field set max_length = 500 where field_key = 'innovation';

insert into biz_form_option (field_id, option_label, option_value, sort_order) values
(100, 'AI应用/智能体', 'app', 1), (100, 'AI视频/短片', 'video', 2), (100, 'AI设计/创意', 'design', 3), (100, 'AI工具/插件', 'tool', 4),
(101, '千问办公', 'qwenwork', 1), (101, '通义千问', 'qwen', 2), (101, '即梦/可灵', 'jimeng', 3), (101, '其他', 'other', 4);

insert into biz_awards_config (award_name, award_level, track, quota, description, sort_order, create_time) values
('特等奖', 'special', 'ALL', 1, '全场最佳', 1, sysdate()),
('一等奖', 'first',   'A', 3, 'A赛道一等奖', 2, sysdate()),
('二等奖', 'second',  'A', 6, 'A赛道二等奖', 3, sysdate()),
('三等奖', 'third',   'A', 10, 'A赛道三等奖', 4, sysdate()),
('一等奖', 'first',   'B', 2, 'B赛道一等奖', 5, sysdate()),
('二等奖', 'second',  'B', 4, 'B赛道二等奖', 6, sysdate()),
('三等奖', 'third',   'B', 8, 'B赛道三等奖', 7, sysdate()),
('最佳人气奖', 'popular', 'ALL', 3, '大众投票排行前列', 8, sysdate());

-- 投票规则参数（sys_config）
insert into sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark) values
('投票-每人总票数上限', 'contest.vote.totalLimit', '10', 'Y', 'admin', sysdate(), '每人整个投票期最多投出的票数'),
('投票-每人每日票数上限', 'contest.vote.dailyLimit', '5', 'Y', 'admin', sysdate(), '每人每天最多投出的票数'),
('投票-最小间隔秒', 'contest.vote.intervalSeconds', '3', 'Y', 'admin', sysdate(), '两次投票最小间隔，防脚本刷票'),
('评审系统-同步地址', 'contest.review.syncUrl', '', 'Y', 'admin', sysdate(), '专家评审系统作品接收端点URL'),
('评审系统-同步密钥', 'contest.review.syncKey', '', 'Y', 'admin', sysdate(), '作品同步接口鉴权密钥');

-- 登录策略：关闭图形验证码 + 开启首次登录强制改密 + 开放自助注册（初始密码 123456 由 sys.user.initPassword 控制）
update sys_config set config_value = 'false' where config_key = 'sys.account.captchaEnabled';
update sys_config set config_value = 'true'  where config_key = 'sys.account.initPasswordModify';
update sys_config set config_value = 'true'  where config_key = 'sys.account.registerUser';

-- 门户管理菜单（挂在系统管理之外的一级目录）
insert into sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark) values
('大赛管理', 0, 5, 'contest', null, 1, 0, 'M', '0', '0', '', 'education', 'admin', sysdate(), '大赛业务管理目录');
set @contestMenuId = last_insert_id();
insert into sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time) values
('赛程管理', @contestMenuId, 1, 'stage', 'contest/stage/index', 1, 0, 'C', '0', '0', 'contest:stage:list', 'time', 'admin', sysdate()),
('作品管理', @contestMenuId, 2, 'project', 'contest/project/index', 1, 0, 'C', '0', '0', 'contest:project:list', 'form', 'admin', sysdate()),
('投票管理', @contestMenuId, 3, 'vote', 'contest/vote/index', 1, 0, 'C', '0', '0', 'contest:vote:list', 'star', 'admin', sysdate()),
('播客管理', @contestMenuId, 4, 'podcast', 'contest/podcast/index', 1, 0, 'C', '0', '0', 'contest:podcast:list', 'sound', 'admin', sysdate()),
('奖项配置', @contestMenuId, 5, 'awards', 'contest/awards/index', 1, 0, 'C', '0', '0', 'contest:awards:list', 'trophy', 'admin', sysdate()),
('获奖公示', @contestMenuId, 6, 'result', 'contest/result/index', 1, 0, 'C', '0', '0', 'contest:result:list', 'list', 'admin', sysdate()),
('表单配置', @contestMenuId, 7, 'form', 'contest/form/index', 1, 0, 'C', '0', '0', 'contest:form:list', 'edit', 'admin', sysdate());
-- 投票管理按钮权限（强制撤回/删除）
set @voteMenuId = (select menu_id from (select menu_id from sys_menu where perms='contest:vote:list' limit 1) t);
insert into sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time) values
('强制撤回', @voteMenuId, 1, '', '', 1, 0, 'F', '0', '0', 'contest:vote:revoke', '#', 'admin', sysdate()),
('删除投票', @voteMenuId, 2, '', '', 1, 0, 'F', '0', '0', 'contest:vote:remove', '#', 'admin', sysdate());
insert into sys_role_menu (role_id, menu_id)
select 1, menu_id from sys_menu where perms in ('contest:vote:revoke','contest:vote:remove')
and not exists (select 1 from (select * from sys_role_menu) rm where rm.role_id=1 and rm.menu_id=sys_menu.menu_id);
