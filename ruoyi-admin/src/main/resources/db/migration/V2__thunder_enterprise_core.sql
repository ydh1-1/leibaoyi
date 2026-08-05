-- 雷暴后端企业化增量迁移：只增加列、索引和新表，不删除历史数据。
-- 执行前必须先运行 sql/preflight_thunder_enterprise.sql，并完成数据库备份。

ALTER TABLE thunder_observation
  ADD COLUMN source_message_id VARCHAR(64) DEFAULT NULL COMMENT '设备报文幂等ID' AFTER simulation_state,
  ADD COLUMN quality_level VARCHAR(16) DEFAULT 'UNKNOWN' COMMENT '观测质量等级' AFTER source_message_id,
  ADD UNIQUE KEY uk_thunder_observation_device_message (device_id, source_message_id);

ALTER TABLE thunder_lightning_event
  ADD COLUMN source_event_id VARCHAR(64) DEFAULT NULL COMMENT '设备侧事件ID' AFTER event_code,
  ADD COLUMN source_message_id VARCHAR(64) DEFAULT NULL COMMENT '所属设备报文ID' AFTER source_event_id,
  ADD UNIQUE KEY uk_thunder_event_device_source (device_id, source_event_id),
  ADD KEY idx_thunder_event_source_message (device_id, source_message_id);

ALTER TABLE thunder_alert_rule
  ADD COLUMN electric_field_rate_threshold DECIMAL(10,2) DEFAULT NULL COMMENT '电场变化率阈值(V/m每秒)' AFTER electric_field_threshold,
  ADD COLUMN field_clear_ratio DECIMAL(5,4) NOT NULL DEFAULT 0.8000 COMMENT '电场解除阈值比例' AFTER electric_field_rate_threshold,
  ADD COLUMN trigger_consecutive_samples INT NOT NULL DEFAULT 1 COMMENT '连续触发样本数' AFTER field_clear_ratio,
  ADD COLUMN clear_consecutive_samples INT NOT NULL DEFAULT 3 COMMENT '连续安全样本数' AFTER trigger_consecutive_samples,
  ADD COLUMN rule_version INT NOT NULL DEFAULT 1 COMMENT '规则版本' AFTER clear_consecutive_samples;

ALTER TABLE thunder_alert
  ADD COLUMN rule_version INT NOT NULL DEFAULT 1 COMMENT '触发规则版本' AFTER alarm_content,
  ADD COLUMN rule_snapshot_json JSON DEFAULT NULL COMMENT '触发规则完整快照' AFTER rule_version,
  ADD COLUMN evidence_json JSON DEFAULT NULL COMMENT '告警证据快照' AFTER rule_snapshot_json,
  ADD COLUMN lock_version INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本' AFTER evidence_json,
  ADD COLUMN active_rule_key VARCHAR(160)
    GENERATED ALWAYS AS (CASE WHEN alert_status IN ('ACTIVE','ACKNOWLEDGED') AND rule_id IS NOT NULL
      THEN CONCAT(station_id, ':', rule_id) ELSE NULL END) STORED,
  ADD COLUMN active_device_key VARCHAR(200)
    GENERATED ALWAYS AS (CASE WHEN alert_status IN ('ACTIVE','ACKNOWLEDGED') AND rule_id IS NULL
      THEN CONCAT(device_id, ':', alarm_type) ELSE NULL END) STORED,
  ADD UNIQUE KEY uk_thunder_alert_active_rule (active_rule_key),
  ADD UNIQUE KEY uk_thunder_alert_active_device (active_device_key);

-- 原始 Demo 表没有关系约束；预检通过后补齐，防止后续产生孤儿业务数据。
ALTER TABLE thunder_device
  ADD CONSTRAINT fk_thunder_device_station FOREIGN KEY (station_id) REFERENCES thunder_station(station_id);
ALTER TABLE thunder_lightning_event
  ADD CONSTRAINT fk_thunder_event_station FOREIGN KEY (station_id) REFERENCES thunder_station(station_id),
  ADD CONSTRAINT fk_thunder_event_device FOREIGN KEY (device_id) REFERENCES thunder_device(device_id);
ALTER TABLE thunder_observation
  ADD CONSTRAINT fk_thunder_observation_station FOREIGN KEY (station_id) REFERENCES thunder_station(station_id),
  ADD CONSTRAINT fk_thunder_observation_device FOREIGN KEY (device_id) REFERENCES thunder_device(device_id);
ALTER TABLE thunder_alert
  ADD CONSTRAINT fk_thunder_alert_station FOREIGN KEY (station_id) REFERENCES thunder_station(station_id),
  ADD CONSTRAINT fk_thunder_alert_device FOREIGN KEY (device_id) REFERENCES thunder_device(device_id),
  ADD CONSTRAINT fk_thunder_alert_rule FOREIGN KEY (rule_id) REFERENCES thunder_alert_rule(rule_id);

CREATE TABLE thunder_device_credential (
  credential_id BIGINT NOT NULL AUTO_INCREMENT,
  device_id BIGINT NOT NULL,
  secret_ciphertext VARCHAR(1024) NOT NULL COMMENT 'AES-GCM密文(Base64: IV+ciphertext)',
  key_version VARCHAR(32) NOT NULL,
  enabled CHAR(1) NOT NULL DEFAULT '1',
  valid_from DATETIME DEFAULT NULL,
  valid_until DATETIME DEFAULT NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (credential_id),
  UNIQUE KEY uk_thunder_credential_device_version (device_id, key_version),
  KEY idx_thunder_credential_device (device_id, enabled),
  CONSTRAINT fk_thunder_credential_device FOREIGN KEY (device_id) REFERENCES thunder_device(device_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='雷暴设备认证凭据';

CREATE TABLE thunder_device_report (
  report_id BIGINT NOT NULL AUTO_INCREMENT,
  device_id BIGINT NOT NULL,
  message_id VARCHAR(64) NOT NULL,
  source_sequence BIGINT NOT NULL,
  request_hash CHAR(64) NOT NULL,
  process_status VARCHAR(16) NOT NULL,
  observation_id BIGINT DEFAULT NULL,
  event_count INT NOT NULL DEFAULT 0,
  failure_reason VARCHAR(1000) DEFAULT NULL,
  received_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  processed_time DATETIME(3) DEFAULT NULL,
  PRIMARY KEY (report_id),
  UNIQUE KEY uk_thunder_report_device_message (device_id, message_id),
  UNIQUE KEY uk_thunder_report_device_sequence (device_id, source_sequence),
  KEY idx_thunder_report_status_time (process_status, received_time),
  CONSTRAINT fk_thunder_report_device FOREIGN KEY (device_id) REFERENCES thunder_device(device_id),
  CONSTRAINT fk_thunder_report_observation FOREIGN KEY (observation_id) REFERENCES thunder_observation(observation_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='雷暴设备报文幂等台账';

CREATE TABLE thunder_alert_outbox (
  outbox_id BIGINT NOT NULL AUTO_INCREMENT,
  alert_id BIGINT NOT NULL,
  event_action VARCHAR(24) NOT NULL,
  payload_json JSON NOT NULL,
  delivery_status VARCHAR(16) NOT NULL,
  attempt_count INT NOT NULL DEFAULT 0,
  next_attempt_time DATETIME(3) NOT NULL,
  locked_by VARCHAR(160) DEFAULT NULL,
  locked_at DATETIME(3) DEFAULT NULL,
  last_error VARCHAR(1000) DEFAULT NULL,
  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  delivered_time DATETIME(3) DEFAULT NULL,
  PRIMARY KEY (outbox_id),
  UNIQUE KEY uk_thunder_outbox_alert_action (alert_id, event_action),
  KEY idx_thunder_outbox_ready (delivery_status, next_attempt_time, outbox_id),
  CONSTRAINT fk_thunder_outbox_alert FOREIGN KEY (alert_id) REFERENCES thunder_alert(alert_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='雷暴告警可靠投递Outbox';

CREATE TABLE thunder_notification_delivery (
  delivery_id BIGINT NOT NULL AUTO_INCREMENT,
  outbox_id BIGINT NOT NULL,
  channel_code VARCHAR(32) NOT NULL,
  delivery_status VARCHAR(16) NOT NULL,
  attempt_count INT NOT NULL DEFAULT 0,
  delivered_time DATETIME(3) DEFAULT NULL,
  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  update_time DATETIME(3) DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (delivery_id),
  UNIQUE KEY uk_thunder_delivery_outbox_channel (outbox_id, channel_code),
  CONSTRAINT fk_thunder_delivery_outbox FOREIGN KEY (outbox_id) REFERENCES thunder_alert_outbox(outbox_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='雷暴告警通道投递台账';

-- 为既有菜单补充企业运维权限；不自动授予非管理员角色，由管理员按职责分配。
SET @device_menu = (SELECT menu_id FROM sys_menu WHERE perms='thunder:device:list' ORDER BY menu_id LIMIT 1);
SET @alert_menu = (SELECT menu_id FROM sys_menu WHERE perms='thunder:alert:list' ORDER BY menu_id LIMIT 1);
INSERT INTO sys_menu
  (menu_name,parent_id,order_num,path,component,query,route_name,is_frame,is_cache,menu_type,
   visible,status,perms,icon,create_by,create_time,remark)
SELECT x.menu_name,x.parent_id,x.order_num,'','','','',1,0,'F','0','0',x.perms,'#','admin',NOW(),x.remark
FROM (
  SELECT '凭据轮换' menu_name,@device_menu parent_id,4 order_num,'thunder:device:credential' perms,
         '轮换设备HMAC凭据' remark UNION ALL
  SELECT '投递查询',@alert_menu,3,'thunder:outbox:list','查询告警Outbox' UNION ALL
  SELECT '死信重试',@alert_menu,4,'thunder:outbox:retry','人工重试DEAD投递'
) x
WHERE x.parent_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM sys_menu m WHERE m.perms=x.perms);
