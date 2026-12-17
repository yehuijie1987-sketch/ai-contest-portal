-- ============================================================
-- 角色体系调整
-- 1. 新增「运营管理员」contest_admin（大赛管理权限，不碰系统管理）
-- 2. 新增「参赛队伍」team（参赛学生独立角色）
-- 3. 收敛「普通角色」common：清空系统管理菜单，堵越权
-- 4. 已确认参赛的用户迁移到「参赛队伍」角色
-- ============================================================

-- 1. 运营管理员（role_id=4）
insert into sys_role (role_id, role_name, role_key, role_sort, data_scope, menu_check_strictly, dept_check_strictly, status, del_flag, create_by, create_time, remark)
values (4, '运营管理员', 'contest_admin', 4, '1', 1, 1, '0', '0', 'admin', sysdate(), '组委会运营：大赛全模块管理，不含系统管理');

-- 2. 参赛队伍（role_id=5）
insert into sys_role (role_id, role_name, role_key, role_sort, data_scope, menu_check_strictly, dept_check_strictly, status, del_flag, create_by, create_time, remark)
values (5, '参赛队伍', 'team', 5, '1', 1, 1, '0', '0', 'admin', sysdate(), '参赛学生：门户投稿/投票/我的作品');

-- 3. 运营管理员授予大赛管理全部菜单（大赛目录2000及其子树2001-2017）
insert into sys_role_menu (role_id, menu_id)
select 4, menu_id from sys_menu where menu_id between 2000 and 2017;

-- 4. 收敛普通角色：清空其全部菜单（参赛走门户，无需后台菜单）
delete from sys_role_menu where role_id = 2;

-- 5. 已确认参赛的用户 → 参赛队伍角色（加team，去common）
insert into sys_user_role (user_id, role_id)
select distinct c.user_id, 5 from biz_contest_confirm c
where c.user_id not in (select user_id from sys_user_role where role_id = 5);
delete from sys_user_role where role_id = 2 and user_id in (select distinct user_id from biz_contest_confirm);