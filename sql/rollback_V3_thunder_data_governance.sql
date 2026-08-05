-- V3 破坏性回滚，仅供变更审核；不得直接执行。
-- 先确认下列查询返回 0。若已有 NULL alert_id，必须从备份恢复关联，不能通过删除台账规避。
SELECT COUNT(*) null_alert_reference_count
FROM thunder_alert_outbox WHERE alert_id IS NULL;

ALTER TABLE thunder_alert_outbox
  DROP FOREIGN KEY fk_thunder_outbox_alert,
  MODIFY alert_id BIGINT NOT NULL,
  ADD CONSTRAINT fk_thunder_outbox_alert FOREIGN KEY (alert_id)
    REFERENCES thunder_alert(alert_id);

ALTER TABLE thunder_device_report
  DROP FOREIGN KEY fk_thunder_report_observation,
  ADD CONSTRAINT fk_thunder_report_observation FOREIGN KEY (observation_id)
    REFERENCES thunder_observation(observation_id);

ALTER TABLE thunder_alert DROP INDEX idx_thunder_alert_governance;
ALTER TABLE thunder_lightning_event DROP INDEX idx_thunder_event_governance;
ALTER TABLE thunder_observation DROP INDEX idx_thunder_observation_governance;

DROP TABLE IF EXISTS thunder_governance_run;
