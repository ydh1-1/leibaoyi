-- 企业数据治理：审计、批处理索引及保留台账的可清理外键策略。
-- 本迁移包含在线大表索引和外键变更，必须先执行只读预检并评估锁表时间。

CREATE TABLE thunder_governance_run (
  run_id BIGINT NOT NULL AUTO_INCREMENT,
  run_code VARCHAR(40) NOT NULL,
  trigger_type VARCHAR(16) NOT NULL,
  requested_by BIGINT DEFAULT NULL,
  observation_before DATETIME NOT NULL,
  event_before DATETIME NOT NULL,
  alert_before DATETIME NOT NULL,
  observation_preview_count BIGINT NOT NULL DEFAULT 0,
  event_preview_count BIGINT NOT NULL DEFAULT 0,
  alert_preview_count BIGINT NOT NULL DEFAULT 0,
  observation_deleted_count BIGINT NOT NULL DEFAULT 0,
  event_deleted_count BIGINT NOT NULL DEFAULT 0,
  alert_deleted_count BIGINT NOT NULL DEFAULT 0,
  run_status VARCHAR(16) NOT NULL,
  error_message VARCHAR(1000) DEFAULT NULL,
  start_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  finish_time DATETIME(3) DEFAULT NULL,
  update_time DATETIME(3) DEFAULT NULL,
  PRIMARY KEY (run_id),
  UNIQUE KEY uk_thunder_governance_run_code (run_code),
  KEY idx_thunder_governance_status_time (run_status, start_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='雷暴数据治理运行审计';

-- 时间列放在索引首位，使预览与分批清理无需扫描整张高频数据表。
ALTER TABLE thunder_observation
  ADD KEY idx_thunder_observation_governance (collect_time, observation_id);
ALTER TABLE thunder_lightning_event
  ADD KEY idx_thunder_event_governance (event_time, event_id);
ALTER TABLE thunder_alert
  ADD KEY idx_thunder_alert_governance (alert_status, clear_time, alert_id);

-- 保留设备报文台账；观测到期删除后只清空台账中的可选引用。
ALTER TABLE thunder_device_report
  DROP FOREIGN KEY fk_thunder_report_observation;
ALTER TABLE thunder_device_report
  ADD CONSTRAINT fk_thunder_report_observation FOREIGN KEY (observation_id)
    REFERENCES thunder_observation(observation_id) ON DELETE SET NULL;

-- 保留通知投递证据和 payload；告警到期删除后只清空 Outbox 的可选引用。
ALTER TABLE thunder_alert_outbox
  DROP FOREIGN KEY fk_thunder_outbox_alert;
ALTER TABLE thunder_alert_outbox
  MODIFY alert_id BIGINT DEFAULT NULL;
ALTER TABLE thunder_alert_outbox
  ADD CONSTRAINT fk_thunder_outbox_alert FOREIGN KEY (alert_id)
    REFERENCES thunder_alert(alert_id) ON DELETE SET NULL;

-- 补充治理最小权限；不自动授予任何非管理员角色。
SET @alert_menu = (SELECT menu_id FROM sys_menu WHERE perms='thunder:alert:list' ORDER BY menu_id LIMIT 1);
INSERT INTO sys_menu
  (menu_name,parent_id,order_num,path,component,query,route_name,is_frame,is_cache,menu_type,
   visible,status,perms,icon,create_by,create_time,remark)
SELECT x.menu_name,x.parent_id,x.order_num,'','','','',1,0,'F','0','0',x.perms,'#','admin',NOW(),x.remark
FROM (
  SELECT '治理状态' menu_name,@alert_menu parent_id,5 order_num,'thunder:governance:status' perms,
         '查看数据保留策略' remark UNION ALL
  SELECT '治理预览',@alert_menu,6,'thunder:governance:preview','只读预览历史数据清理范围' UNION ALL
  SELECT '治理执行',@alert_menu,7,'thunder:governance:clean','确认并执行历史数据分批清理' UNION ALL
  SELECT '治理审计',@alert_menu,8,'thunder:governance:audit','分页查询数据治理运行审计'
) x
WHERE x.parent_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM sys_menu m WHERE m.perms=x.perms);
