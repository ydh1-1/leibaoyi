-- V3 数据治理迁移只读预检。本脚本不修改数据库。
-- orphan_count 必须为 0；同时记录大表行数，用于评估在线索引和维护窗口。

SELECT COUNT(*) orphan_count FROM thunder_device_report r
LEFT JOIN thunder_observation o ON o.observation_id=r.observation_id
WHERE r.observation_id IS NOT NULL AND o.observation_id IS NULL;

SELECT COUNT(*) orphan_count FROM thunder_alert_outbox o
LEFT JOIN thunder_alert a ON a.alert_id=o.alert_id
WHERE o.alert_id IS NOT NULL AND a.alert_id IS NULL;

SELECT 'thunder_observation' table_name, COUNT(*) row_count FROM thunder_observation
UNION ALL
SELECT 'thunder_lightning_event', COUNT(*) FROM thunder_lightning_event
UNION ALL
SELECT 'thunder_alert', COUNT(*) FROM thunder_alert;
