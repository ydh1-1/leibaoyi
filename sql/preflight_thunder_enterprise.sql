-- 只读预检：执行企业迁移前确认重复活动告警、重复设备消息和孤儿数据。
-- 所有查询均应返回 0 行或 orphan_count=0；本脚本不会修改数据库。

SELECT station_id, rule_id, COUNT(*) duplicate_count
FROM thunder_alert
WHERE alert_status IN ('ACTIVE','ACKNOWLEDGED') AND rule_id IS NOT NULL
GROUP BY station_id, rule_id HAVING COUNT(*) > 1;

SELECT device_id, alarm_type, COUNT(*) duplicate_count
FROM thunder_alert
WHERE alert_status IN ('ACTIVE','ACKNOWLEDGED') AND rule_id IS NULL
GROUP BY device_id, alarm_type HAVING COUNT(*) > 1;

SELECT COUNT(*) orphan_count FROM thunder_device d
LEFT JOIN thunder_station s ON s.station_id=d.station_id WHERE s.station_id IS NULL;

SELECT COUNT(*) orphan_count FROM thunder_observation o
LEFT JOIN thunder_device d ON d.device_id=o.device_id WHERE d.device_id IS NULL;

SELECT COUNT(*) orphan_count FROM thunder_observation o
LEFT JOIN thunder_station s ON s.station_id=o.station_id WHERE s.station_id IS NULL;

SELECT COUNT(*) orphan_count FROM thunder_lightning_event e
LEFT JOIN thunder_device d ON d.device_id=e.device_id WHERE d.device_id IS NULL;

SELECT COUNT(*) orphan_count FROM thunder_lightning_event e
LEFT JOIN thunder_station s ON s.station_id=e.station_id WHERE s.station_id IS NULL;

SELECT COUNT(*) orphan_count FROM thunder_alert a
LEFT JOIN thunder_station s ON s.station_id=a.station_id WHERE s.station_id IS NULL;

SELECT COUNT(*) orphan_count FROM thunder_alert a
LEFT JOIN thunder_device d ON d.device_id=a.device_id
WHERE a.device_id IS NOT NULL AND d.device_id IS NULL;

SELECT COUNT(*) orphan_count FROM thunder_alert a
LEFT JOIN thunder_alert_rule r ON r.rule_id=a.rule_id
WHERE a.rule_id IS NOT NULL AND r.rule_id IS NULL;

SELECT VERSION() mysql_version;
