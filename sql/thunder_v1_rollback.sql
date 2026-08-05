-- =====================================================================
-- 机场雷暴监测预警系统 V1 - 第一阶段回滚脚本
-- 文件：sql/thunder_v1_rollback.sql
--
-- ⚠️ 重要声明：
--   本脚本【仅适用于尚未产生正式 V1 业务数据的开发阶段】。
--   如果开发库中已经产生了 V1 业务数据（观测、雷电事件、告警、设备日志），
--   请勿直接执行本脚本；应先通过数据库备份恢复，或用迁移脚本单独处理。
--
-- 执行顺序（重要）：
--   1. 先恢复站点/设备显示名称与状态、规则、sys_config（此时新增列仍存在）
--   2. 再删除新增表与新增列
--   这样可避免"列已删但 UPDATE 仍引用该列"的依赖错误。
-- =====================================================================

-- ---------------------------------------------------------------------
-- 第 1 步：恢复被本阶段修改的种子数据（此时新增列仍存在）
-- 安全策略：
--   * 只在记录仍处于"V1 seed 写入状态"时才恢复（带 WHERE 条件），
--     不覆盖用户在 seed 之后对同名记录的其它修改。
--   * 规则按 alarm_level 稳定业务键更新，不清空整表。
-- ---------------------------------------------------------------------

-- 1.1 恢复站点显示名称及状态（仅当仍为 V1 seed 状态时）
UPDATE thunder_station
SET station_name = '昌平城区站',
    airport_id   = NULL,
    status       = '0',
    remark       = '仅用于模拟展示',
    update_time  = NOW()
WHERE station_code = 'ST001' AND station_name = '机场雷暴监测站01';

UPDATE thunder_station
SET status      = '0',
    remark      = '仅用于模拟展示',
    update_time = NOW()
WHERE station_code IN ('ST002', 'ST003')
  AND status = '1' AND remark = 'V1停用保留';

-- 1.2 恢复设备显示名称、角色及状态（仅当仍为 V1 seed 状态时）
UPDATE thunder_device
SET device_name = '昌平城区站组合雷暴仪',
    device_role = 'PRIMARY',
    status      = '0',
    remark      = '模拟设备',
    update_time = NOW()
WHERE device_code = 'TH001' AND device_name = '机场雷暴仪01';

UPDATE thunder_device
SET status      = '0',
    device_role = 'PRIMARY',
    remark      = '模拟设备',
    update_time = NOW()
WHERE device_code IN ('TH002', 'TH003')
  AND status = '1' AND remark = 'V1停用保留';

-- 1.3 删除本阶段新增的 sys_config 数据（只删 V1 明确的 config_key）
DELETE FROM sys_config WHERE config_key IN (
  'thunder.simulator.enabled',
  'thunder.simulator.intervalSeconds',
  'thunder.simulator.mode',
  'thunder.simulator.minDistance',
  'thunder.simulator.maxDistance',
  'thunder.simulator.lightningProbability',
  'thunder.simulator.faultProbability',
  'thunder.simulator.autoAlarm',
  'thunder.device.commErrorSeconds',
  'thunder.device.offlineSeconds',
  'thunder.alert.releaseWaitMinutes'
);

-- 1.4 恢复被本阶段修改的规则种子
--     V1 seed 将 level 1-4 的 rule_name/level_name/level_color/remark 改为机场场景，
--     并将 all_clear_minutes 从 1 改为 15。此处按 alarm_level 稳定业务键还原为
--     thunder_demo.sql 原值（仅当该等级仍处于 V1 seed 写入状态时）。
UPDATE thunder_alert_rule
SET rule_name           = '提示级规则',
    level_name          = '提示',
    level_color         = '#409EFF',
    all_clear_minutes   = 1,
    remark              = 'Demo默认值，可配置',
    update_time         = NOW()
WHERE alarm_level = 1 AND rule_name = '蓝色监视规则';

UPDATE thunder_alert_rule
SET rule_name           = '注意级规则',
    level_name          = '注意',
    level_color         = '#E6A23C',
    all_clear_minutes   = 1,
    remark              = 'Demo默认值，可配置',
    update_time         = NOW()
WHERE alarm_level = 2 AND rule_name = '黄色关注规则';

UPDATE thunder_alert_rule
SET rule_name           = '预警级规则',
    level_name          = '预警',
    level_color         = '#F56C6C',
    all_clear_minutes   = 1,
    remark              = 'Demo默认值，可配置',
    update_time         = NOW()
WHERE alarm_level = 3 AND rule_name = '橙色警告规则';

UPDATE thunder_alert_rule
SET rule_name           = '危险级规则',
    level_name          = '危险',
    level_color         = '#B71C1C',
    all_clear_minutes   = 1,
    remark              = 'Demo默认值，可配置',
    update_time         = NOW()
WHERE alarm_level = 4 AND rule_name = '红色危险规则';

-- ---------------------------------------------------------------------
-- 第 2 步：删除本阶段新增的 3 张表
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS thunder_alert_log;
DROP TABLE IF EXISTS thunder_device_log;
DROP TABLE IF EXISTS thunder_airport;

-- ---------------------------------------------------------------------
-- 第 3 步：删除本阶段 V1 明确新增的字段（幂等：列存在才删）
--
-- ⚠️ 回滚删除范围声明：
--   下列列是本阶段 V1 明确新增的字段，不属于旧系统基线，删除是安全的：
--     thunder_station.airport_id（V1 新增）
--     thunder_device.device_role / protocol_type / receive_count / communication_error_count（V1 新增）
--     thunder_observation.field_change_rate / nearest_direction（V1 新增）
--     thunder_alert.latest_distance / latest_direction / dispose_* / release_type（V1 新增）
--
--   【以下存量基线修复列不纳入本回滚删除】——它们是 Mapper/实体已依赖但
--   thunder_demo.sql 建表缺失的列，旧系统本应存在，删除会破坏既有功能：
--     thunder_observation.source_message_id / quality_level
--     thunder_alert.lock_version / rule_version / rule_snapshot_json / evidence_json
--     thunder_alert_rule.field_clear_ratio / trigger_consecutive_samples / clear_consecutive_samples / rule_version
--     thunder_lightning_event.source_event_id / source_message_id
--
--   如需连同这些基线修复列一并回退到 thunder_demo.sql 原始结构，
--   请先确认旧系统确实运行在缺失这些列的 demo 结构上，再手工执行删除。
-- ---------------------------------------------------------------------

-- thunder_station 删除 airport_id 及其索引
SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'thunder_station'
    AND COLUMN_NAME = 'airport_id');
SET @sql = IF(@c > 0, 'ALTER TABLE thunder_station DROP COLUMN airport_id', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @i = (SELECT COUNT(*) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'thunder_station'
    AND INDEX_NAME = 'idx_thunder_station_airport');
SET @sql = IF(@i > 0, 'ALTER TABLE thunder_station DROP INDEX idx_thunder_station_airport', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- thunder_device 删除新增列（逆序删，避免位置依赖）
SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'thunder_device'
    AND COLUMN_NAME = 'communication_error_count');
SET @sql = IF(@c > 0, 'ALTER TABLE thunder_device DROP COLUMN communication_error_count', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'thunder_device'
    AND COLUMN_NAME = 'receive_count');
SET @sql = IF(@c > 0, 'ALTER TABLE thunder_device DROP COLUMN receive_count', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'thunder_device'
    AND COLUMN_NAME = 'protocol_type');
SET @sql = IF(@c > 0, 'ALTER TABLE thunder_device DROP COLUMN protocol_type', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'thunder_device'
    AND COLUMN_NAME = 'device_role');
SET @sql = IF(@c > 0, 'ALTER TABLE thunder_device DROP COLUMN device_role', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- thunder_observation 删除新增列
SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'thunder_observation'
    AND COLUMN_NAME = 'nearest_direction');
SET @sql = IF(@c > 0, 'ALTER TABLE thunder_observation DROP COLUMN nearest_direction', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'thunder_observation'
    AND COLUMN_NAME = 'field_change_rate');
SET @sql = IF(@c > 0, 'ALTER TABLE thunder_observation DROP COLUMN field_change_rate', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- thunder_alert 删除新增列（逆序）
SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'thunder_alert'
    AND COLUMN_NAME = 'release_type');
SET @sql = IF(@c > 0, 'ALTER TABLE thunder_alert DROP COLUMN release_type', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'thunder_alert'
    AND COLUMN_NAME = 'dispose_time');
SET @sql = IF(@c > 0, 'ALTER TABLE thunder_alert DROP COLUMN dispose_time', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'thunder_alert'
    AND COLUMN_NAME = 'dispose_user_name');
SET @sql = IF(@c > 0, 'ALTER TABLE thunder_alert DROP COLUMN dispose_user_name', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'thunder_alert'
    AND COLUMN_NAME = 'dispose_content');
SET @sql = IF(@c > 0, 'ALTER TABLE thunder_alert DROP COLUMN dispose_content', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'thunder_alert'
    AND COLUMN_NAME = 'dispose_status');
SET @sql = IF(@c > 0, 'ALTER TABLE thunder_alert DROP COLUMN dispose_status', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'thunder_alert'
    AND COLUMN_NAME = 'latest_direction');
SET @sql = IF(@c > 0, 'ALTER TABLE thunder_alert DROP COLUMN latest_direction', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'thunder_alert'
    AND COLUMN_NAME = 'latest_distance');
SET @sql = IF(@c > 0, 'ALTER TABLE thunder_alert DROP COLUMN latest_distance', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- =====================================================================
-- 完成提示
-- =====================================================================
SELECT 'thunder_v1_rollback.sql 执行完成' AS result;
