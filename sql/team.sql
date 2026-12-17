-- registration.sql 后执行一次。历史确认记录各自成为一队，不解析作品里的自由文本。
alter table biz_contest_event add team_min int not null default 1, add team_max int not null default 5,
  add work_max int not null default 1, add member_edit tinyint not null default 1;
create table biz_team (
  team_id bigint primary key auto_increment, school_id bigint not null, contest_id bigint not null,
  team_name varchar(80) not null, leader_id bigint not null,
  unique key uk_team_name(school_id,contest_id,team_name)
) engine=InnoDB default charset=utf8mb4;
create table biz_team_invite (
  token char(32) primary key, team_id bigint not null, real_name varchar(64) not null,
  student_no varchar(32) not null, unique key uk_invite(team_id,student_no),
  foreign key (team_id) references biz_team(team_id)
) engine=InnoDB default charset=utf8mb4;
alter table biz_contest_confirm add team_id bigint, add index idx_team(team_id);
alter table biz_project add team_id bigint, add revision int not null default 0, add index idx_team(team_id);
insert into biz_team(team_id,school_id,contest_id,team_name,leader_id)
 select confirm_id,school_id,contest_id,concat(real_name,'队-',confirm_id),user_id from biz_contest_confirm;
update biz_contest_confirm set team_id=confirm_id;
update biz_project p join biz_contest_confirm c on c.school_id=p.school_id and c.contest_id=p.contest_id and c.user_id=p.user_id
 set p.team_id=c.team_id;
create table biz_team_import (
  batch_id bigint primary key auto_increment, school_id bigint not null, contest_id bigint not null,
  operator_name varchar(64) not null, imported int not null, created int not null, failed int not null,
  import_time datetime not null default current_timestamp, key idx_batch(school_id,contest_id,batch_id)
) engine=InnoDB default charset=utf8mb4;
