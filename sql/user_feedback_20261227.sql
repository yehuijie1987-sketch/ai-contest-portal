-- 作品运营退回修改：理由存储；操作人、时间及动作继续由 biz_project_log 审计。
-- 在既有 biz_project 表上执行一次，不重跑建表脚本。
alter table biz_project
    add column work_url varchar(500) default null comment '作品访问地址，与演示视频分离' after demo_url,
    add column return_reason varchar(1000) default null comment '运营退回修改理由' after status;

insert into sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
select '门户-作品广场', 'contest.portal.worksEnabled', 'true', 'Y', 'admin', sysdate(), 'true/false，控制作品广场、公开详情和公开媒体预览'
where not exists (select 1 from sys_config where config_key = 'contest.portal.worksEnabled');

-- 运营退回和受控预览所需的编辑权限；父菜单按现有作品列表权限定位，不依赖固定菜单ID。
insert into sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type,
                      visible, status, perms, icon, create_by, create_time, remark)
select '作品编辑与退回', parent.menu_id, 90, '', null, 1, 0, 'F', '0', '0',
       'contest:project:edit', '#', 'admin', sysdate(), '作品编辑、上下架、退回及受控预览'
from sys_menu parent
where parent.perms = 'contest:project:list'
  and not exists (select 1 from sys_menu where perms = 'contest:project:edit');

insert into sys_role_menu (role_id, menu_id)
select 2, menu.menu_id from sys_menu menu
where menu.perms = 'contest:project:edit'
  and not exists (select 1 from sys_role_menu where role_id = 2 and menu_id = menu.menu_id);
