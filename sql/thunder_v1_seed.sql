-- =====================================================================
-- 机场雷暴监测预警系统 V1 - 第一阶段种子数据（仅 DML）
-- 文件：sql/thunder_v1_seed.sql
-- 说明：
--   1. 只做初始化演示数据：机场、站点/设备改名与停用、距离规则、sys_config。
--   2. 可重复执行：不产生重复机场/规则/sys_config，唯一键不冲突。
--   3. 不创建菜单和权限数据（菜单权限见 thunder_v1_menu.sql，本阶段不执行）。
--   4. 不修改数据库密码、连接地址、Redis、端口和现有鉴权配置。
--   5. 保留 ST001 / TH001 编码不变，仅修改显示名称。
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. 新增示范机场（幂等：airport_code 唯一）
-- ---------------------------------------------------------------------
INSERT INTO thunder_airport
  (airport_code, airport_name, longitude, latitude, address, status, remark, create_by, create_time)
SELECT 'AIRPORT_DEMO', '示范机场', 116.231000, 40.221000, '北京市昌平区', '0', 'V1单机场演示', 'admin', NOW()
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM thunder_airport WHERE airport_code = 'AIRPORT_DEMO');

-- 取出示范机场ID
SET @airport_id = (SELECT airport_id FROM thunder_airport WHERE airport_code = 'AIRPORT_DEMO' LIMIT 1);

-- ---------------------------------------------------------------------
-- 2. 站点改名与关联机场（幂等 UPDATE）
--    ST001 -> 机场雷暴监测站01，启用，关联示范机场
--    ST002/ST003 -> 停用保留
-- ---------------------------------------------------------------------
UPDATE thunder_station
SET station_name = '机场雷暴监测站01',
    airport_id   = @airport_id,
    status       = '0',
    remark       = 'V1机场场景启用站',
    update_time  = NOW()
WHERE station_code = 'ST001';

UPDATE thunder_station
SET status      = '1',
    remark      = 'V1停用保留',
    update_time = NOW()
WHERE station_code IN ('ST002', 'ST003') AND status = '0';

-- ---------------------------------------------------------------------
-- 3. 设备改名与角色（幂等 UPDATE，编码保留 TH001）
--    TH001 -> 机场雷暴仪01，PRIMARY，启用
--    TH002/TH003 -> 停用保留
-- ---------------------------------------------------------------------
UPDATE thunder_device
SET device_name = '机场雷暴仪01',
    device_role = 'PRIMARY',
    status      = '0',
    remark      = 'V1机场场景主雷暴仪',
    update_time = NOW()
WHERE device_code = 'TH001';

UPDATE thunder_device
SET status      = '1',
    device_role = 'STANDBY',
    remark      = 'V1停用保留',
    update_time = NOW()
WHERE device_code IN ('TH002', 'TH003') AND status = '0';

-- ---------------------------------------------------------------------
-- 4. 初始化四级距离规则（红/橙/黄/蓝）
--    复用现有 thunder_alert_rule 表；alarm_level 唯一键 uk_thunder_rule_level 保证幂等
--    语义：triggered = distance <= outer_distance；inner 仅影响 INNER/OUTER 标记
--    解除等待时间不存此表（统一读 sys_config.thunder.alert.releaseWaitMinutes）
-- ---------------------------------------------------------------------
INSERT INTO thunder_alert_rule
  (rule_name, alarm_level, inner_distance, outer_distance, strike_count_threshold,
   statistics_window_seconds, electric_field_threshold, electric_field_rate_threshold,
   all_clear_minutes, include_cloud_lightning, enabled, level_name, level_color, sort_order, remark)
VALUES
  ('蓝色监视规则', 1, 20, 30, 1, 60, 2000, 500, 15, '1', '1', '蓝色监视', '#409EFF', 1, 'V1距离规则：20<distance<=30km'),
  ('黄色关注规则', 2, 10, 20, 3, 60, 4000, 800, 15, '1', '1', '黄色关注', '#E6A23C', 2, 'V1距离规则：10<distance<=20km'),
  ('橙色警告规则', 3, 5, 10, 5, 60, 6000, 1200, 15, '1', '1', '橙色警告', '#F56C6C', 3, 'V1距离规则：5<distance<=10km'),
  ('红色危险规则', 4, 0, 5, 8, 60, 8000, 1500, 15, '1', '1', '红色危险', '#B71C1C', 4, 'V1距离规则：0<=distance<=5km')
ON DUPLICATE KEY UPDATE
  rule_name = VALUES(rule_name),
  inner_distance = VALUES(inner_distance),
  outer_distance = VALUES(outer_distance),
  level_name = VALUES(level_name),
  level_color = VALUES(level_color),
  remark = VALUES(remark),
  enabled = '1',
  update_time = NOW();

-- ---------------------------------------------------------------------
-- 5. 初始化 sys_config（幂等：config_key 无唯一索引，用 NOT EXISTS）
--    config_type='N'：普通可编辑参数（依据若依 UserConstants.YES='Y' 内置不可删）
-- ---------------------------------------------------------------------
INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '雷暴模拟器-开关', 'thunder.simulator.enabled', 'true', 'N', 'admin', NOW(), '模拟器是否开启'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'thunder.simulator.enabled');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '雷暴模拟器-数据间隔(秒)', 'thunder.simulator.intervalSeconds', '2', 'N', 'admin', NOW(), '数据生成间隔'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'thunder.simulator.intervalSeconds');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '雷暴模拟器-模式', 'thunder.simulator.mode', 'NORMAL', 'N', 'admin', NOW(), 'NORMAL/APPROACHING/LEAVING/DEVICE_FAULT'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'thunder.simulator.mode');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '雷暴模拟器-最小雷电距离(km)', 'thunder.simulator.minDistance', '2', 'N', 'admin', NOW(), ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'thunder.simulator.minDistance');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '雷暴模拟器-最大雷电距离(km)', 'thunder.simulator.maxDistance', '50', 'N', 'admin', NOW(), ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'thunder.simulator.maxDistance');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '雷暴模拟器-雷电事件概率', 'thunder.simulator.lightningProbability', '0.2', 'N', 'admin', NOW(), ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'thunder.simulator.lightningProbability');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '雷暴模拟器-设备故障概率', 'thunder.simulator.faultProbability', '0.01', 'N', 'admin', NOW(), ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'thunder.simulator.faultProbability');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '雷暴模拟器-自动制造告警', 'thunder.simulator.autoAlarm', 'true', 'N', 'admin', NOW(), ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'thunder.simulator.autoAlarm');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '雷暴设备-通信异常阈值(秒)', 'thunder.device.commErrorSeconds', '60', 'N', 'admin', NOW(), '连续N秒未收数据->通信异常'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'thunder.device.commErrorSeconds');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '雷暴设备-离线阈值(秒)', 'thunder.device.offlineSeconds', '120', 'N', 'admin', NOW(), '连续N秒未收数据->离线'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'thunder.device.offlineSeconds');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '雷暴告警-无雷电自动解除等待(分钟)', 'thunder.alert.releaseWaitMinutes', '15', 'N', 'admin', NOW(), '无雷电等待时间'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'thunder.alert.releaseWaitMinutes');

-- =====================================================================
-- 完成提示
-- =====================================================================
SELECT 'thunder_v1_seed.sql 执行完成' AS result;
