-- 破坏性回滚脚本，仅供审核和灾难回退；不得直接执行。
-- 执行会删除企业化新增表和列，必须先停机并完整备份。

DROP TABLE IF EXISTS thunder_notification_delivery;
DROP TABLE IF EXISTS thunder_alert_outbox;
DROP TABLE IF EXISTS thunder_device_report;
DROP TABLE IF EXISTS thunder_device_credential;

ALTER TABLE thunder_alert
  DROP FOREIGN KEY fk_thunder_alert_rule,
  DROP FOREIGN KEY fk_thunder_alert_device,
  DROP FOREIGN KEY fk_thunder_alert_station;
ALTER TABLE thunder_observation
  DROP FOREIGN KEY fk_thunder_observation_device,
  DROP FOREIGN KEY fk_thunder_observation_station;
ALTER TABLE thunder_lightning_event
  DROP FOREIGN KEY fk_thunder_event_device,
  DROP FOREIGN KEY fk_thunder_event_station;
ALTER TABLE thunder_device
  DROP FOREIGN KEY fk_thunder_device_station;

ALTER TABLE thunder_alert
  DROP INDEX uk_thunder_alert_active_device,
  DROP INDEX uk_thunder_alert_active_rule,
  DROP COLUMN active_device_key,
  DROP COLUMN active_rule_key,
  DROP COLUMN lock_version,
  DROP COLUMN evidence_json,
  DROP COLUMN rule_snapshot_json,
  DROP COLUMN rule_version;

ALTER TABLE thunder_alert_rule
  DROP COLUMN rule_version,
  DROP COLUMN clear_consecutive_samples,
  DROP COLUMN trigger_consecutive_samples,
  DROP COLUMN field_clear_ratio;

ALTER TABLE thunder_lightning_event
  DROP INDEX idx_thunder_event_source_message,
  DROP INDEX uk_thunder_event_device_source,
  DROP COLUMN source_message_id,
  DROP COLUMN source_event_id;

ALTER TABLE thunder_observation
  DROP INDEX uk_thunder_observation_device_message,
  DROP COLUMN quality_level,
  DROP COLUMN source_message_id;
