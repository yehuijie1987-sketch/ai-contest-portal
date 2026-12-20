-- 学校内学号/工号登录与随机初始密码导出；存量库仅执行一次
create table if not exists biz_school_identity (
    id bigint auto_increment primary key,
    school_id bigint not null,
    user_id bigint not null,
    identity_no varchar(32) not null,
    login_name varchar(30) not null,
    create_time datetime default current_timestamp,
    unique key uk_school_identity (school_id, identity_no),
    unique key uk_school_identity_user (school_id, user_id),
    key idx_identity_login (login_name)
) engine=innodb default charset=utf8mb4 comment='学校内学号工号与登录账号映射';

create table if not exists biz_initial_credential (
    credential_id bigint auto_increment primary key,
    school_id bigint not null,
    contest_id bigint not null,
    team_id bigint null,
    user_id bigint not null,
    batch_no varchar(32) not null,
    identity_no varchar(32) not null,
    real_name varchar(64) not null,
    login_name varchar(30) not null,
    college varchar(128) null,
    password_cipher text null,
    export_time datetime null,
    create_time datetime default current_timestamp,
    unique key uk_initial_user_event (school_id, contest_id, user_id),
    key idx_initial_pending (school_id, contest_id, export_time)
) engine=innodb default charset=utf8mb4 comment='新建账号随机初始密码加密暂存与导出记录';

-- 新建初始密码账号必须首次改密
update sys_config set config_value='true' where config_key='sys.account.initPasswordModify';

-- 为已有团队账号补齐学校内学号/工号映射，已存在的映射不覆盖
insert ignore into biz_school_identity(school_id,user_id,identity_no,login_name)
select c.school_id,c.user_id,upper(trim(c.student_no)),u.user_name
from biz_contest_confirm c join sys_user u on u.user_id=c.user_id
where c.student_no is not null and trim(c.student_no)<>'';
