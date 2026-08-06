-- 雷暴监测系统 权限简化迁移（第二阶段）
-- 目标：
--   1. 移除普通角色（role_id=2）对「系统管理」的全部授权（用户管理/角色管理及其按钮）
--   2. 授予普通角色全部「雷暴监测」菜单（根目录 + 各级子菜单/按钮）
--   3. 角色2名称从「普通角色」改为「普通用户」
--   4. 删除冗余角色 role_id=100（用户自建测试角色，无用户关联）
-- 幂等：可重复执行；已存在的关系不会重复插入。
-- 说明：菜单 id 采用运行时动态查询（以 path='thunder' 定位），不硬编码 2000-2026。

-- 1. 移除角色2的系统管理授权（系统管理目录/用户管理/角色管理及其按钮）
DELETE FROM sys_role_menu
WHERE role_id = 2
  AND menu_id IN (
    SELECT menu_id FROM (
      SELECT 1 AS menu_id UNION ALL SELECT 100 UNION ALL SELECT 101
      UNION ALL SELECT 1000 UNION ALL SELECT 1001 UNION ALL SELECT 1002 UNION ALL SELECT 1003
      UNION ALL SELECT 1004 UNION ALL SELECT 1005 UNION ALL SELECT 1006 UNION ALL SELECT 1007
      UNION ALL SELECT 1008 UNION ALL SELECT 1009 UNION ALL SELECT 1010 UNION ALL SELECT 1011
    ) t
  );

-- 2. 授予角色2全部雷暴菜单（根目录 + 子菜单 + 按钮，最多三层）
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT 2, menu_id FROM sys_menu
WHERE menu_id IN (
  -- 根目录（path='thunder'）
  SELECT menu_id FROM sys_menu WHERE parent_id=0 AND path='thunder'
  UNION
  -- 二级：父为雷暴根
  SELECT menu_id FROM sys_menu WHERE parent_id IN (SELECT menu_id FROM sys_menu WHERE parent_id=0 AND path='thunder')
  UNION
  -- 三级：父为雷暴二级
  SELECT menu_id FROM sys_menu WHERE parent_id IN (
    SELECT menu_id FROM sys_menu WHERE parent_id IN (SELECT menu_id FROM sys_menu WHERE parent_id=0 AND path='thunder')
  )
)
AND NOT EXISTS (SELECT 1 FROM sys_role_menu srm WHERE srm.role_id=2 AND srm.menu_id=sys_menu.menu_id);

-- 3. 角色2更名为「普通用户」
UPDATE sys_role SET role_name='普通用户' WHERE role_id=2;

-- 4. 删除冗余角色 role_id=100（及其全部关联数据）
DELETE FROM sys_user_role WHERE role_id = 100;
DELETE FROM sys_role_menu WHERE role_id = 100;
DELETE FROM sys_role_dept WHERE role_id = 100;
DELETE FROM sys_role WHERE role_id = 100;
