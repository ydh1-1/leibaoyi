package com.ruoyi.system.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.system.mapper.ThunderDeviceMapper;

/**
 * 与模拟器独立的真实设备健康检查任务。
 * <p>无论模拟数据源是否启用，都会检查心跳超时、创建设备告警并解除已恢复告警。</p>
 */
@Service
public class ThunderDeviceHealthService
{
    @Autowired private ThunderDeviceMapper deviceMapper;
    @Autowired private ThunderAlertEvaluator alertEvaluator;
    @Value("${thunder.device.heartbeat-timeout-seconds:60}")
    private long heartbeatTimeoutSeconds;

    /** Spring 调度入口；无输入输出，设备状态、设备告警和 Outbox 在同一事务提交。 */
    @Scheduled(fixedDelayString = "${thunder.device.health-check-interval-millis:10000}")
    @Transactional
    public void checkDeviceHealth()
    {
        deviceMapper.markHeartbeatTimeoutOffline(heartbeatTimeoutSeconds);
        alertEvaluator.evaluateDeviceHealth();
        alertEvaluator.clearRecoveredDeviceAlerts();
    }
}
