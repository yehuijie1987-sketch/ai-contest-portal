-- 单次增量升级。依赖 roles.sql 与 tenant.sql，已有参赛记录保留。
alter table biz_contest_event add column registration_mode varchar(10) not null default 'self' comment 'self自主 import名单 both并用';
alter table biz_contest_confirm add column source varchar(10) not null default 'self' comment 'self自主 import名单';

set @contestRoot = (select menu_id from sys_menu where path='contest' and parent_id=0 limit 1);
insert into sys_menu (menu_name,parent_id,order_num,path,component,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time)
values ('报名管理',@contestRoot,1,'registration','contest/registration/index',1,1,'C','0','0','contest:registration:list','peoples','admin',sysdate());
set @registration = last_insert_id();
insert into sys_menu (menu_name,parent_id,order_num,path,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time) values
('报名方式设置',@registration,1,'#',1,0,'F','0','0','contest:registration:edit','#','admin',sysdate()),
('报名名单导入',@registration,2,'#',1,0,'F','0','0','contest:registration:import','#','admin',sysdate()),
('报名名单导出',@registration,3,'#',1,0,'F','0','0','contest:registration:export','#','admin',sysdate());
insert ignore into sys_role_menu(role_id,menu_id)
select r.role_id,m.menu_id from sys_role r cross join sys_menu m
where r.role_key='contest_admin' and (m.menu_id=@registration or m.parent_id=@registration);
