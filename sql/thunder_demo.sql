-- 雷暴监测预警系统 Demo（第一阶段）
-- 说明：本脚本仅创建 thunder_ 业务表并插入演示数据/菜单，不删除任何现有对象或数据。
-- 站点坐标为北京昌平区内真实位置，用于 ECharts 加载昌平区行政区边界的真实地图展示。

CREATE TABLE IF NOT EXISTS thunder_station (
  station_id       BIGINT NOT NULL AUTO_INCREMENT COMMENT '监测站ID',
  station_code     VARCHAR(32) NOT NULL COMMENT '监测站编码',
  station_name     VARCHAR(64) NOT NULL COMMENT '监测站名称',
  longitude        DECIMAL(10,6) DEFAULT NULL COMMENT '经度（北京昌平区坐标）',
  latitude         DECIMAL(10,6) DEFAULT NULL COMMENT '纬度（北京昌平区坐标）',
  address          VARCHAR(255) DEFAULT NULL COMMENT '地址',
  status           CHAR(1) DEFAULT '0' COMMENT '状态（0正常 1停用）',
  remark           VARCHAR(500) DEFAULT NULL COMMENT '备注',
  create_by        VARCHAR(64) DEFAULT '' COMMENT '创建者',
  create_time      DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by        VARCHAR(64) DEFAULT '' COMMENT '更新者',
  update_time      DATETIME DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (station_id),
  UNIQUE KEY uk_thunder_station_code (station_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='雷暴监测站';

CREATE TABLE IF NOT EXISTS thunder_device (
  device_id              BIGINT NOT NULL AUTO_INCREMENT COMMENT '设备ID',
  device_code            VARCHAR(32) NOT NULL COMMENT '设备编码',
  device_name            VARCHAR(64) NOT NULL COMMENT '设备名称',
  station_id             BIGINT NOT NULL COMMENT '监测站ID',
  device_type            VARCHAR(32) NOT NULL COMMENT '设备类型',
  device_model           VARCHAR(64) DEFAULT NULL COMMENT '设备型号',
  device_ip              VARCHAR(64) DEFAULT NULL COMMENT '设备IP',
  device_port            INT DEFAULT NULL COMMENT '设备端口',
  online_status          CHAR(1) DEFAULT '1' COMMENT '在线状态（1在线 0离线）',
  running_status         VARCHAR(32) DEFAULT 'NORMAL' COMMENT '运行状态',
  last_heartbeat_time    DATETIME DEFAULT NULL COMMENT '最后心跳时间',
  last_data_time         DATETIME DEFAULT NULL COMMENT '最后数据时间',
  software_version       VARCHAR(32) DEFAULT NULL COMMENT '软件版本',
  status                 CHAR(1) DEFAULT '0' COMMENT '状态（0正常 1停用）',
  remark                 VARCHAR(500) DEFAULT NULL COMMENT '备注',
  create_by              VARCHAR(64) DEFAULT '' COMMENT '创建者',
  create_time            DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by              VARCHAR(64) DEFAULT '' COMMENT '更新者',
  update_time            DATETIME DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (device_id),
  UNIQUE KEY uk_thunder_device_code (device_code),
  KEY idx_thunder_device_station (station_id),
  KEY idx_thunder_device_heartbeat (last_heartbeat_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='雷暴监测设备';

CREATE TABLE IF NOT EXISTS thunder_lightning_event (
  event_id          BIGINT NOT NULL AUTO_INCREMENT COMMENT '雷击事件ID',
  event_code        VARCHAR(48) NOT NULL COMMENT '事件编码',
  station_id        BIGINT NOT NULL COMMENT '监测站ID',
  device_id         BIGINT NOT NULL COMMENT '设备ID',
  event_time        DATETIME NOT NULL COMMENT '事件时间',
  distance_km       DECIMAL(8,2) DEFAULT NULL COMMENT '雷击距离km',
  distance_range    VARCHAR(32) DEFAULT NULL COMMENT '距离区间',
  direction         DECIMAL(6,2) DEFAULT NULL COMMENT '方位角',
  lightning_type    VARCHAR(32) DEFAULT 'UNKNOWN' COMMENT '雷击类型',
  polarity          VARCHAR(16) DEFAULT NULL COMMENT '极性',
  amplitude         DECIMAL(10,2) DEFAULT NULL COMMENT '幅值kA',
  strike_latitude   DECIMAL(10,6) DEFAULT NULL COMMENT '雷击纬度',
  strike_longitude  DECIMAL(10,6) DEFAULT NULL COMMENT '雷击经度',
  quality_level     VARCHAR(16) DEFAULT NULL COMMENT '质量等级',
  create_time       DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (event_id),
  UNIQUE KEY uk_thunder_event_code (event_code),
  KEY idx_thunder_event_station_time (station_id, event_time),
  KEY idx_thunder_event_device_time (device_id, event_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='模拟雷击事件';

CREATE TABLE IF NOT EXISTS thunder_observation (
  observation_id    BIGINT NOT NULL AUTO_INCREMENT COMMENT '观测ID',
  station_id        BIGINT NOT NULL COMMENT '监测站ID',
  device_id         BIGINT NOT NULL COMMENT '设备ID',
  electric_field    DECIMAL(10,2) DEFAULT NULL COMMENT '电场强度',
  strike_count_1min INT DEFAULT 0 COMMENT '最近一分钟雷击次数',
  nearest_distance  DECIMAL(8,2) DEFAULT NULL COMMENT '最近雷击距离km',
  thunder_level     INT DEFAULT 0 COMMENT '雷暴等级',
  simulation_state  VARCHAR(24) DEFAULT 'CLEAR' COMMENT '模拟状态',
  collect_time      DATETIME NOT NULL COMMENT '采集时间',
  create_time       DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (observation_id),
  KEY idx_thunder_observation_device_time (device_id, collect_time),
  KEY idx_thunder_observation_station_time (station_id, collect_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='雷暴连续观测';

CREATE TABLE IF NOT EXISTS thunder_alert_rule (
  rule_id                    BIGINT NOT NULL AUTO_INCREMENT COMMENT '规则ID',
  rule_name                  VARCHAR(64) NOT NULL COMMENT '规则名称',
  alarm_level                INT NOT NULL COMMENT '告警等级',
  inner_distance             DECIMAL(8,2) DEFAULT NULL COMMENT '内圈距离km',
  outer_distance             DECIMAL(8,2) DEFAULT NULL COMMENT '外圈距离km',
  strike_count_threshold     INT DEFAULT NULL COMMENT '统计窗口雷击阈值',
  statistics_window_seconds  INT DEFAULT 60 COMMENT '统计窗口秒数',
  electric_field_threshold   DECIMAL(10,2) DEFAULT NULL COMMENT '电场绝对值阈值',
  electric_field_rate_threshold DECIMAL(10,2) DEFAULT NULL COMMENT '电场变化率阈值(V/m每秒)，电场微分',
  all_clear_minutes          INT DEFAULT 1 COMMENT '安全解除等待分钟',
  include_cloud_lightning    CHAR(1) DEFAULT '1' COMMENT '是否包含云闪',
  enabled                    CHAR(1) DEFAULT '1' COMMENT '是否启用',
  level_name                 VARCHAR(32) NOT NULL COMMENT '等级名称',
  level_color                VARCHAR(16) NOT NULL COMMENT '等级颜色',
  sort_order                 INT DEFAULT 0 COMMENT '排序',
  remark                     VARCHAR(500) DEFAULT NULL COMMENT '备注',
  create_time                DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time                DATETIME DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (rule_id),
  UNIQUE KEY uk_thunder_rule_level (alarm_level)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='雷暴告警规则';

CREATE TABLE IF NOT EXISTS thunder_alert (
  alert_id            BIGINT NOT NULL AUTO_INCREMENT COMMENT '告警ID',
  alert_code          VARCHAR(48) NOT NULL COMMENT '告警编码',
  station_id          BIGINT NOT NULL COMMENT '监测站ID',
  device_id           BIGINT DEFAULT NULL COMMENT '设备ID',
  rule_id             BIGINT DEFAULT NULL COMMENT '规则ID',
  alarm_level         INT NOT NULL COMMENT '告警等级',
  alarm_type          VARCHAR(32) NOT NULL COMMENT '告警类型',
  alarm_content       VARCHAR(500) NOT NULL COMMENT '告警内容',
  alert_status        VARCHAR(24) DEFAULT 'ACTIVE' COMMENT '告警状态',
  first_event_time    DATETIME NOT NULL COMMENT '首次事件时间',
  active_time         DATETIME NOT NULL COMMENT '激活时间',
  last_event_time     DATETIME NOT NULL COMMENT '最后事件时间',
  acknowledge_time    DATETIME DEFAULT NULL COMMENT '确认时间',
  acknowledge_user    VARCHAR(64) DEFAULT NULL COMMENT '确认人',
  clear_time          DATETIME DEFAULT NULL COMMENT '解除时间',
  handle_remark       VARCHAR(500) DEFAULT NULL COMMENT '处理备注',
  create_time         DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time         DATETIME DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (alert_id),
  UNIQUE KEY uk_thunder_alert_code (alert_code),
  KEY idx_thunder_alert_station_status (station_id, alert_status),
  KEY idx_thunder_alert_rule_status (rule_id, alert_status),
  KEY idx_thunder_alert_device_type_status (device_id, alarm_type, alert_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='雷暴告警';

INSERT INTO thunder_station
  (station_code, station_name, longitude, latitude, address, status, remark, create_by)
VALUES
  ('ST001', '昌平城区站', 116.231000, 40.221000, '北京市昌平区城区', '0', '模拟站点（昌平城区）', 'admin'),
  ('ST002', '回龙观站', 116.337000, 40.071000, '北京市昌平区回龙观', '0', '模拟站点（回龙观）', 'admin'),
  ('ST003', '沙河高教园站', 116.292000, 40.122000, '北京市昌平区沙河高教园', '0', '模拟站点（沙河高教园）', 'admin')
ON DUPLICATE KEY UPDATE station_name=VALUES(station_name), longitude=VALUES(longitude),
  latitude=VALUES(latitude), address=VALUES(address), update_time=NOW();

INSERT INTO thunder_device
  (device_code, device_name, station_id, device_type, device_model, device_ip, device_port,
   online_status, running_status, last_heartbeat_time, last_data_time, software_version, status, remark, create_by)
SELECT 'TH001', '昌平城区站组合雷暴仪', station_id, 'COMPOSITE', 'DEMO-C100', '127.0.0.1', 9101,
       '1', 'NORMAL', NOW(), NOW(), '1.0.0-demo', '0', '模拟设备', 'admin'
FROM thunder_station WHERE station_code='ST001'
ON DUPLICATE KEY UPDATE station_id=VALUES(station_id), device_type='COMPOSITE', update_time=NOW();

INSERT INTO thunder_device
  (device_code, device_name, station_id, device_type, device_model, device_ip, device_port,
   online_status, running_status, last_heartbeat_time, last_data_time, software_version, status, remark, create_by)
SELECT 'TH002', '回龙观站组合雷暴仪', station_id, 'COMPOSITE', 'DEMO-C100', '127.0.0.1', 9102,
       '1', 'NORMAL', NOW(), NOW(), '1.0.0-demo', '0', '模拟设备', 'admin'
FROM thunder_station WHERE station_code='ST002'
ON DUPLICATE KEY UPDATE station_id=VALUES(station_id), device_type='COMPOSITE', update_time=NOW();

INSERT INTO thunder_device
  (device_code, device_name, station_id, device_type, device_model, device_ip, device_port,
   online_status, running_status, last_heartbeat_time, last_data_time, software_version, status, remark, create_by)
SELECT 'TH003', '沙河高教园站组合雷暴仪', station_id, 'COMPOSITE', 'DEMO-C100', '127.0.0.1', 9103,
       '1', 'NORMAL', NOW(), NOW(), '1.0.0-demo', '0', '模拟设备', 'admin'
FROM thunder_station WHERE station_code='ST003'
ON DUPLICATE KEY UPDATE station_id=VALUES(station_id), device_type='COMPOSITE', update_time=NOW();

INSERT INTO thunder_alert_rule
  (rule_name, alarm_level, inner_distance, outer_distance, strike_count_threshold,
   statistics_window_seconds, electric_field_threshold, electric_field_rate_threshold, all_clear_minutes,
   include_cloud_lightning, enabled, level_name, level_color, sort_order, remark)
VALUES
  ('提示级规则', 1, 20, 30, 1, 60, 2000, 500, 1, '1', '1', '提示', '#409EFF', 1, 'Demo默认值，可配置'),
  ('注意级规则', 2, 10, 20, 3, 60, 4000, 800, 1, '1', '1', '注意', '#E6A23C', 2, 'Demo默认值，可配置'),
  ('预警级规则', 3, 5, 10, 5, 60, 6000, 1200, 1, '1', '1', '预警', '#F56C6C', 3, 'Demo默认值，可配置'),
  ('危险级规则', 4, 0, 5, 8, 60, 8000, 1500, 1, '1', '1', '危险', '#B71C1C', 4, 'Demo默认值，可配置')
ON DUPLICATE KEY UPDATE
  rule_name=VALUES(rule_name), inner_distance=VALUES(inner_distance),
  outer_distance=VALUES(outer_distance), level_name=VALUES(level_name),
  level_color=VALUES(level_color), electric_field_rate_threshold=VALUES(electric_field_rate_threshold),
  update_time=NOW();

-- 兼容已有库：若 electric_field_rate_threshold 列不存在则补充
SET @has_rate_col = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='thunder_alert_rule'
  AND COLUMN_NAME='electric_field_rate_threshold');
SET @ddl = IF(@has_rate_col=0,
  'ALTER TABLE thunder_alert_rule ADD COLUMN electric_field_rate_threshold DECIMAL(10,2) DEFAULT NULL COMMENT ''电场变化率阈值(V/m每秒)'' AFTER electric_field_threshold',
  'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 菜单与按钮权限（按 path/perms 幂等插入）
INSERT INTO sys_menu
  (menu_name,parent_id,order_num,path,component,query,route_name,is_frame,is_cache,menu_type,
   visible,status,perms,icon,create_by,create_time,remark)
SELECT '雷暴监测',0,4,'thunder',NULL,'','',1,0,'M','0','0','','monitor','admin',NOW(),'雷暴监测目录'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=0 AND path='thunder');
SET @thunder_parent = (SELECT menu_id FROM sys_menu WHERE parent_id=0 AND path='thunder' ORDER BY menu_id LIMIT 1);

INSERT INTO sys_menu
  (menu_name,parent_id,order_num,path,component,query,route_name,is_frame,is_cache,menu_type,
   visible,status,perms,icon,create_by,create_time,remark)
SELECT '综合监控',@thunder_parent,1,'monitor','thunder/monitor/index','','ThunderMonitor',1,0,'C','0','0',
       'thunder:monitor:view','dashboard','admin',NOW(),'雷暴态势综合监控'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@thunder_parent AND path='monitor');
INSERT INTO sys_menu
  (menu_name,parent_id,order_num,path,component,query,route_name,is_frame,is_cache,menu_type,
   visible,status,perms,icon,create_by,create_time,remark)
SELECT '监测站管理',@thunder_parent,2,'station','thunder/station/index','','ThunderStation',1,0,'C','0','0',
       'thunder:station:list','tree','admin',NOW(),'雷暴监测站管理'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@thunder_parent AND path='station');
INSERT INTO sys_menu
  (menu_name,parent_id,order_num,path,component,query,route_name,is_frame,is_cache,menu_type,
   visible,status,perms,icon,create_by,create_time,remark)
SELECT '设备管理',@thunder_parent,3,'device','thunder/device/index','','ThunderDevice',1,0,'C','0','0',
       'thunder:device:list','server','admin',NOW(),'雷暴设备管理'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@thunder_parent AND path='device');
INSERT INTO sys_menu
  (menu_name,parent_id,order_num,path,component,query,route_name,is_frame,is_cache,menu_type,
   visible,status,perms,icon,create_by,create_time,remark)
SELECT '雷击事件',@thunder_parent,4,'event','thunder/event/index','','ThunderEvent',1,0,'C','0','0',
       'thunder:event:list','list','admin',NOW(),'雷击事件历史'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@thunder_parent AND path='event');
INSERT INTO sys_menu
  (menu_name,parent_id,order_num,path,component,query,route_name,is_frame,is_cache,menu_type,
   visible,status,perms,icon,create_by,create_time,remark)
SELECT '告警管理',@thunder_parent,5,'alert','thunder/alert/index','','ThunderAlert',1,0,'C','0','0',
       'thunder:alert:list','warning','admin',NOW(),'雷暴告警历史'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@thunder_parent AND path='alert');
INSERT INTO sys_menu
  (menu_name,parent_id,order_num,path,component,query,route_name,is_frame,is_cache,menu_type,
   visible,status,perms,icon,create_by,create_time,remark)
SELECT '告警规则',@thunder_parent,6,'rule','thunder/rule/index','','ThunderRule',1,0,'C','0','0',
       'thunder:rule:list','edit','admin',NOW(),'雷暴告警规则'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id=@thunder_parent AND path='rule');

SET @station_menu = (SELECT menu_id FROM sys_menu WHERE parent_id=@thunder_parent AND path='station' LIMIT 1);
SET @device_menu = (SELECT menu_id FROM sys_menu WHERE parent_id=@thunder_parent AND path='device' LIMIT 1);
SET @event_menu = (SELECT menu_id FROM sys_menu WHERE parent_id=@thunder_parent AND path='event' LIMIT 1);
SET @alert_menu = (SELECT menu_id FROM sys_menu WHERE parent_id=@thunder_parent AND path='alert' LIMIT 1);
SET @rule_menu = (SELECT menu_id FROM sys_menu WHERE parent_id=@thunder_parent AND path='rule' LIMIT 1);
SET @monitor_menu = (SELECT menu_id FROM sys_menu WHERE parent_id=@thunder_parent AND path='monitor' LIMIT 1);

INSERT INTO sys_menu (menu_name,parent_id,order_num,path,component,query,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon,create_by,create_time,remark)
SELECT x.menu_name,x.parent_id,x.order_num,'','','','',1,0,'F','0','0',x.perms,'#','admin',NOW(),''
FROM (
  SELECT '站点查询' menu_name,@station_menu parent_id,1 order_num,'thunder:station:query' perms UNION ALL
  SELECT '站点新增',@station_menu,2,'thunder:station:add' UNION ALL
  SELECT '站点修改',@station_menu,3,'thunder:station:edit' UNION ALL
  SELECT '站点删除',@station_menu,4,'thunder:station:remove' UNION ALL
  SELECT '设备查询',@device_menu,1,'thunder:device:query' UNION ALL
  SELECT '设备新增',@device_menu,2,'thunder:device:add' UNION ALL
  SELECT '设备修改',@device_menu,3,'thunder:device:edit' UNION ALL
  SELECT '凭据轮换',@device_menu,4,'thunder:device:credential' UNION ALL
  SELECT '事件查询',@event_menu,1,'thunder:event:query' UNION ALL
  SELECT '告警查询',@alert_menu,1,'thunder:alert:query' UNION ALL
  SELECT '告警确认',@alert_menu,2,'thunder:alert:acknowledge' UNION ALL
  SELECT '投递查询',@alert_menu,3,'thunder:outbox:list' UNION ALL
  SELECT '死信重试',@alert_menu,4,'thunder:outbox:retry' UNION ALL
  SELECT '规则查询',@rule_menu,1,'thunder:rule:query' UNION ALL
  SELECT '规则新增',@rule_menu,2,'thunder:rule:add' UNION ALL
  SELECT '规则修改',@rule_menu,3,'thunder:rule:edit' UNION ALL
  SELECT '模拟控制',@monitor_menu,1,'thunder:simulation:control' UNION ALL
  SELECT '地图态势',@monitor_menu,2,'thunder:gis:view' UNION ALL
  SELECT '统计报表',@monitor_menu,3,'thunder:stats:view'
) x
WHERE NOT EXISTS (SELECT 1 FROM sys_menu m WHERE m.perms=x.perms);

-- ============================================================
-- 权限简化：普通角色（role_id=2）只保留雷暴菜单，移除系统管理
-- 与 sql/thunder_permissions_v2.sql 保持一致（幂等，可重复执行）
-- ============================================================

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
  SELECT menu_id FROM sys_menu WHERE parent_id=0 AND path='thunder'
  UNION
  SELECT menu_id FROM sys_menu WHERE parent_id IN (SELECT menu_id FROM sys_menu WHERE parent_id=0 AND path='thunder')
  UNION
  SELECT menu_id FROM sys_menu WHERE parent_id IN (
    SELECT menu_id FROM sys_menu WHERE parent_id IN (SELECT menu_id FROM sys_menu WHERE parent_id=0 AND path='thunder')
  )
)
AND NOT EXISTS (SELECT 1 FROM sys_role_menu srm WHERE srm.role_id=2 AND srm.menu_id=sys_menu.menu_id);

-- 3. 角色2更名为「普通用户」（若种子未初始化该角色则无副作用）
UPDATE sys_role SET role_name='普通用户' WHERE role_id=2;

-- 4. 删除冗余角色 role_id=100（及其全部关联数据）
DELETE FROM sys_user_role WHERE role_id = 100;
DELETE FROM sys_role_menu WHERE role_id = 100;
DELETE FROM sys_role_dept WHERE role_id = 100;
DELETE FROM sys_role WHERE role_id = 100;
