-- =====================================================================
-- 机场雷暴监测预警系统 V1 - 第一阶段 Schema（仅 DDL）
-- 文件：sql/thunder_v1_schema.sql
-- 说明：
--   1. 本文件只负责建表与加列，不含任何业务种子数据（见 seed 文件）。
--   2. 全部使用幂等写法：表已存在则跳过；列已存在则跳过。
--   3. 可重复执行，重复执行不产生重复表/重复字段/重复索引。
--   4. 不修改数据库密码、连接地址、Redis、端口和现有鉴权配置。
--   5. 正式表名仅使用：
--        thunder_observation / thunder_lightning_event / thunder_alert / thunder_alert_rule
--      不创建 thunder_realtime / thunder_event / thunder_alarm / thunder_alarm_rule。
-- =====================================================================

-- ---------------------------------------------------------------------
-- 幂等辅助：根据 information_schema 判断列是否存在并动态补列
-- 兼容 MySQL 5.7 / 8.0（不依赖 MySQL 8.0.29 的 ADD COLUMN IF NOT EXISTS）
-- ---------------------------------------------------------------------

-- 说明：下面每个“动态加列”块用一条存储过程风格的用户变量实现：
--   SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE ...);
--   SET @sql = IF(@c=0, 'ALTER TABLE ... ADD COLUMN ...', 'SELECT 1');
--   PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- =====================================================================
-- 1. 新建 thunder_airport（机场信息表）
-- =====================================================================
CREATE TABLE IF NOT EXISTS thunder_airport (
  airport_id    BIGINT       NOT NULL AUTO_INCREMENT COMMENT '机场ID',
  airport_code  VARCHAR(32)  NOT NULL COMMENT '机场编码',
  airport_name  VARCHAR(64)  NOT NULL COMMENT '机场名称',
  longitude     DECIMAL(10,6) DEFAULT NULL COMMENT '经度',
  latitude      DECIMAL(10,6) DEFAULT NULL COMMENT '纬度',
  address       VARCHAR(255) DEFAULT NULL COMMENT '地址',
  status        CHAR(1)      DEFAULT '0' COMMENT '状态（0启用 1停用）',
  remark        VARCHAR(500) DEFAULT NULL COMMENT '备注',
  create_by     VARCHAR(64)  DEFAULT '' COMMENT '创建者',
  create_time   DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by     VARCHAR(64)  DEFAULT '' COMMENT '更新者',
  update_time   DATETIME     DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (airport_id),
  UNIQUE KEY uk_thunder_airport_code (airport_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='雷暴机场（V1单机场）';

-- =====================================================================
-- 2. 新建 thunder_device_log（设备日志表）
-- =====================================================================
CREATE TABLE IF NOT EXISTS thunder_device_log (
  log_id        BIGINT       NOT NULL AUTO_INCREMENT COMMENT '日志ID',
  device_id     BIGINT       NOT NULL COMMENT '设备ID',
  log_type      VARCHAR(32)  NOT NULL COMMENT '日志类型',
  log_level     VARCHAR(16)  DEFAULT 'INFO' COMMENT '日志级别(INFO/WARN/ERROR)',
  log_content   VARCHAR(500) DEFAULT NULL COMMENT '日志内容',
  event_time    DATETIME     NOT NULL COMMENT '发生时间',
  create_time   DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (log_id),
  KEY idx_thunder_device_log_device_time (device_id, event_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='雷暴设备日志';

-- =====================================================================
-- 3. 新建 thunder_alert_log（告警状态变化日志表）
-- =====================================================================
CREATE TABLE IF NOT EXISTS thunder_alert_log (
  log_id        BIGINT       NOT NULL AUTO_INCREMENT COMMENT '日志ID',
  alert_id      BIGINT       NOT NULL COMMENT '告警ID',
  device_id     BIGINT       DEFAULT NULL COMMENT '设备ID',
  action        VARCHAR(24)  NOT NULL COMMENT '动作(NEW/ESCALATE/ACKNOWLEDGE/DISPOSE/CLEAR/RELEASE)',
  from_level    INT          DEFAULT NULL COMMENT '原等级(0=无)',
  to_level      INT          DEFAULT NULL COMMENT '新等级',
  alarm_level   INT          DEFAULT NULL COMMENT '当前等级',
  content       VARCHAR(500) DEFAULT NULL COMMENT '描述',
  operator      VARCHAR(64)  DEFAULT 'system' COMMENT '操作人',
  create_time   DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (log_id),
  KEY idx_thunder_alert_log_alert (alert_id),
  KEY idx_thunder_alert_log_device_time (device_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='雷暴告警状态变化日志';

-- =====================================================================
-- 4. thunder_station 增加 airport_id（所属机场）
-- =====================================================================
SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'thunder_station'
    AND COLUMN_NAME = 'airport_id');
SET @sql = IF(@c = 0,
  'ALTER TABLE thunder_station ADD COLUMN airport_id BIGINT DEFAULT NULL COMMENT ''所属机场ID（V1单机场）'' AFTER station_name',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 补充索引：机场→站点
SET @i = (SELECT COUNT(*) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'thunder_station'
    AND INDEX_NAME = 'idx_thunder_station_airport');
SET @sql = IF(@i = 0,
  'ALTER TABLE thunder_station ADD INDEX idx_thunder_station_airport (airport_id)',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- =====================================================================
-- 5. thunder_device 增加 device_role / protocol_type / receive_count / communication_error_count
-- =====================================================================
SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'thunder_device'
    AND COLUMN_NAME = 'device_role');
SET @sql = IF(@c = 0,
  'ALTER TABLE thunder_device ADD COLUMN device_role VARCHAR(16) DEFAULT ''PRIMARY'' COMMENT ''设备角色(PRIMARY/STANDBY/AUXILIARY)'' AFTER device_type',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'thunder_device'
    AND COLUMN_NAME = 'protocol_type');
SET @sql = IF(@c = 0,
  'ALTER TABLE thunder_device ADD COLUMN protocol_type VARCHAR(32) DEFAULT ''SIMULATED'' COMMENT ''通信协议'' AFTER device_role',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'thunder_device'
    AND COLUMN_NAME = 'communication_error_count');
SET @sql = IF(@c = 0,
  'ALTER TABLE thunder_device ADD COLUMN communication_error_count INT DEFAULT 0 COMMENT ''通信异常次数'' AFTER protocol_type',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'thunder_device'
    AND COLUMN_NAME = 'receive_count');
SET @sql = IF(@c = 0,
  'ALTER TABLE thunder_device ADD COLUMN receive_count BIGINT DEFAULT 0 COMMENT ''数据接收次数'' AFTER communication_error_count',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- =====================================================================
-- 6. thunder_observation 增加 field_change_rate / nearest_direction
--    并补齐既有 Mapper 依赖但 demo 建表缺失的 source_message_id / quality_level
-- =====================================================================
SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'thunder_observation'
    AND COLUMN_NAME = 'field_change_rate');
SET @sql = IF(@c = 0,
  'ALTER TABLE thunder_observation ADD COLUMN field_change_rate DECIMAL(10,2) DEFAULT NULL COMMENT ''电场变化率(V/m每秒)'' AFTER electric_field',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'thunder_observation'
    AND COLUMN_NAME = 'nearest_direction');
SET @sql = IF(@c = 0,
  'ALTER TABLE thunder_observation ADD COLUMN nearest_direction VARCHAR(16) DEFAULT NULL COMMENT ''最近雷电方位(西北/东南等)'' AFTER nearest_distance',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 既有 Mapper 依赖列补齐（存量基线缺陷，幂等）
SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'thunder_observation'
    AND COLUMN_NAME = 'source_message_id');
SET @sql = IF(@c = 0,
  'ALTER TABLE thunder_observation ADD COLUMN source_message_id VARCHAR(64) DEFAULT NULL COMMENT ''源报文ID'' AFTER simulation_state',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'thunder_observation'
    AND COLUMN_NAME = 'quality_level');
SET @sql = IF(@c = 0,
  'ALTER TABLE thunder_observation ADD COLUMN quality_level VARCHAR(16) DEFAULT ''UNKNOWN'' COMMENT ''数据质量等级(A/B/C)'' AFTER source_message_id',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- =====================================================================
-- 7. thunder_alert 增加最终确认的非重复字段
--    并补齐既有 Mapper 依赖但 demo 建表缺失的 lock_version / rule_version /
--    rule_snapshot_json / evidence_json
--    （不新增 alarm_no / trigger_reason / release_status / release_time /
--      level_name / level_color —— 后两者由 join thunder_alert_rule 提供）
-- =====================================================================
SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'thunder_alert'
    AND COLUMN_NAME = 'latest_distance');
SET @sql = IF(@c = 0,
  'ALTER TABLE thunder_alert ADD COLUMN latest_distance DECIMAL(8,2) DEFAULT NULL COMMENT ''最近雷电距离km'' AFTER alarm_content',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'thunder_alert'
    AND COLUMN_NAME = 'latest_direction');
SET @sql = IF(@c = 0,
  'ALTER TABLE thunder_alert ADD COLUMN latest_direction VARCHAR(16) DEFAULT NULL COMMENT ''最近雷电方位'' AFTER latest_distance',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'thunder_alert'
    AND COLUMN_NAME = 'dispose_status');
SET @sql = IF(@c = 0,
  'ALTER TABLE thunder_alert ADD COLUMN dispose_status VARCHAR(24) DEFAULT ''PENDING'' COMMENT ''处置状态(PENDING/IN_PROGRESS/COMPLETED)'' AFTER last_event_time',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'thunder_alert'
    AND COLUMN_NAME = 'dispose_content');
SET @sql = IF(@c = 0,
  'ALTER TABLE thunder_alert ADD COLUMN dispose_content VARCHAR(500) DEFAULT NULL COMMENT ''处置内容(复选+补充)'' AFTER dispose_status',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'thunder_alert'
    AND COLUMN_NAME = 'dispose_user_name');
SET @sql = IF(@c = 0,
  'ALTER TABLE thunder_alert ADD COLUMN dispose_user_name VARCHAR(64) DEFAULT NULL COMMENT ''处置人'' AFTER dispose_content',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'thunder_alert'
    AND COLUMN_NAME = 'dispose_time');
SET @sql = IF(@c = 0,
  'ALTER TABLE thunder_alert ADD COLUMN dispose_time DATETIME DEFAULT NULL COMMENT ''处置时间'' AFTER dispose_user_name',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'thunder_alert'
    AND COLUMN_NAME = 'release_type');
SET @sql = IF(@c = 0,
  'ALTER TABLE thunder_alert ADD COLUMN release_type VARCHAR(16) DEFAULT NULL COMMENT ''解除方式(AUTO自动/MANUAL人工)'' AFTER dispose_time',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 既有 Mapper 依赖列补齐（存量基线缺陷，幂等）
-- 注意顺序：rule_version → rule_snapshot_json → evidence_json → lock_version
-- （lock_version 的 AFTER evidence_json 依赖 evidence_json 已创建）
SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'thunder_alert'
    AND COLUMN_NAME = 'rule_version');
SET @sql = IF(@c = 0,
  'ALTER TABLE thunder_alert ADD COLUMN rule_version INT DEFAULT 1 COMMENT ''规则版本'' AFTER alarm_type',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'thunder_alert'
    AND COLUMN_NAME = 'rule_snapshot_json');
SET @sql = IF(@c = 0,
  'ALTER TABLE thunder_alert ADD COLUMN rule_snapshot_json VARCHAR(2000) DEFAULT NULL COMMENT ''规则快照JSON'' AFTER rule_version',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'thunder_alert'
    AND COLUMN_NAME = 'evidence_json');
SET @sql = IF(@c = 0,
  'ALTER TABLE thunder_alert ADD COLUMN evidence_json VARCHAR(2000) DEFAULT NULL COMMENT ''判定证据JSON'' AFTER rule_snapshot_json',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'thunder_alert'
    AND COLUMN_NAME = 'lock_version');
SET @sql = IF(@c = 0,
  'ALTER TABLE thunder_alert ADD COLUMN lock_version INT DEFAULT 0 COMMENT ''乐观锁版本'' AFTER evidence_json',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- =====================================================================
-- 8. thunder_alert_rule 补齐既有 Mapper 依赖但 demo 建表缺失的列
-- =====================================================================
SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'thunder_alert_rule'
    AND COLUMN_NAME = 'field_clear_ratio');
SET @sql = IF(@c = 0,
  'ALTER TABLE thunder_alert_rule ADD COLUMN field_clear_ratio DECIMAL(4,2) DEFAULT 0.80 COMMENT ''解除电场阈值比例(迟滞)'' AFTER electric_field_rate_threshold',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'thunder_alert_rule'
    AND COLUMN_NAME = 'trigger_consecutive_samples');
SET @sql = IF(@c = 0,
  'ALTER TABLE thunder_alert_rule ADD COLUMN trigger_consecutive_samples INT DEFAULT 1 COMMENT ''触发连续样本数'' AFTER field_clear_ratio',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'thunder_alert_rule'
    AND COLUMN_NAME = 'clear_consecutive_samples');
SET @sql = IF(@c = 0,
  'ALTER TABLE thunder_alert_rule ADD COLUMN clear_consecutive_samples INT DEFAULT 3 COMMENT ''解除连续样本数'' AFTER trigger_consecutive_samples',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'thunder_alert_rule'
    AND COLUMN_NAME = 'rule_version');
SET @sql = IF(@c = 0,
  'ALTER TABLE thunder_alert_rule ADD COLUMN rule_version INT DEFAULT 1 COMMENT ''规则版本'' AFTER clear_consecutive_samples',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- =====================================================================
-- 9. thunder_lightning_event 补齐既有 Mapper 依赖但 demo 建表缺失的列
-- =====================================================================
SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'thunder_lightning_event'
    AND COLUMN_NAME = 'source_event_id');
SET @sql = IF(@c = 0,
  'ALTER TABLE thunder_lightning_event ADD COLUMN source_event_id VARCHAR(64) DEFAULT NULL COMMENT ''源事件ID'' AFTER event_code',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'thunder_lightning_event'
    AND COLUMN_NAME = 'source_message_id');
SET @sql = IF(@c = 0,
  'ALTER TABLE thunder_lightning_event ADD COLUMN source_message_id VARCHAR(64) DEFAULT NULL COMMENT ''源报文ID'' AFTER source_event_id',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- =====================================================================
-- 完成提示（不产生副作用）
-- =====================================================================
SELECT 'thunder_v1_schema.sql 执行完成' AS result;
