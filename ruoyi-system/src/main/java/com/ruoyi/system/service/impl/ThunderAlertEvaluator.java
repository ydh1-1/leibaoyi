package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;
import com.alibaba.fastjson2.JSON;
import com.ruoyi.system.domain.ThunderAlert;
import com.ruoyi.system.domain.ThunderAlertRule;
import com.ruoyi.system.domain.ThunderDevice;
import com.ruoyi.system.domain.ThunderLightningEvent;
import com.ruoyi.system.domain.ThunderObservation;
import com.ruoyi.system.event.ThunderAlertEvent;
import com.ruoyi.system.mapper.ThunderAlertMapper;
import com.ruoyi.system.mapper.ThunderAlertRuleMapper;
import com.ruoyi.system.mapper.ThunderDeviceMapper;
import com.ruoyi.system.mapper.ThunderLightningEventMapper;
import com.ruoyi.system.service.evaluation.ThunderAlertDecision;
import com.ruoyi.system.service.evaluation.ThunderEvaluationContext;
import com.ruoyi.system.service.evaluation.ThunderRuleEngine;
import com.ruoyi.system.service.IThunderAlertOutboxService;

/**
 * 雷暴告警判定引擎。
 * <p>从模拟器中抽离，供所有数据源（模拟/HTTP上报）共用同一套判定逻辑。</p>
 *
 * <p>判定规则（第四层算法增强）：</p>
 * <ul>
 *   <li><b>距离两级阈值</b>：进入外圈 outerDistance 触发告警，进入内圈 innerDistance 升级（ESCALATE）；</li>
 *   <li><b>频次判定</b>：统计窗口内雷击次数达到阈值触发；</li>
 *   <li><b>电场微分判定</b>：电场绝对值越限触发；电场变化率 electricFieldRateThreshold 越限触发
 *       （滤除缓变干扰，减少误报）。</li>
 * </ul>
 */
@Component
public class ThunderAlertEvaluator
{
    private static final Logger log = LoggerFactory.getLogger(ThunderAlertEvaluator.class);
    private static final DefaultRedisScript<Long> COUNTER_SCRIPT = new DefaultRedisScript<>(
            "local value=redis.call('INCR',KEYS[1]); redis.call('EXPIRE',KEYS[1],ARGV[1]); return value;",
            Long.class);

    @Autowired private ThunderAlertMapper alertMapper;
    @Autowired private ThunderAlertRuleMapper ruleMapper;
    @Autowired private ThunderDeviceMapper deviceMapper;
    @Autowired private ThunderLightningEventMapper eventMapper;
    @Autowired private IThunderAlertOutboxService outboxService;
    @Autowired private ThunderRuleEngine ruleEngine;
    @Autowired private StringRedisTemplate redisTemplate;

    @Value("${thunder.alert.counter-ttl-seconds:3600}")
    private long counterTtlSeconds = 3600;

    /**
     * 使用显式上一样本评估天气告警，避免服务重启或多实例切换造成变化率上下文丢失。
     * @param previous 当前观测写入前读取到的上一有效观测；没有历史时可为 null
     */
    public void evaluateWeather(ThunderDevice device, ThunderObservation observation,
            ThunderLightningEvent event, ThunderObservation previous)
    {
        List<ThunderAlertRule> rules = ruleMapper.selectEnabledRules();
        Date now = observation.getCollectTime() == null ? new Date() : observation.getCollectTime();
        Date lastLightning = eventMapper.selectLastEventTimeByStation(device.getStationId(), now);
        for (ThunderAlertRule rule : rules)
        {
            int strikes = eventMapper.countRecentEvents(device.getStationId(), device.getDeviceId(),
                    rule.getStatisticsWindowSeconds() == null ? 60 : rule.getStatisticsWindowSeconds(),
                    "1".equals(rule.getIncludeCloudLightning()), now);
            ThunderAlert open = alertMapper.selectOpenByStationRule(device.getStationId(), rule.getRuleId());
            ThunderAlertDecision decision = ruleEngine.evaluate(rule,
                    new ThunderEvaluationContext(observation, previous, strikes, lastLightning, open != null));
            String evidenceJson = JSON.toJSONString(decision.getEvidence(), "yyyy-MM-dd HH:mm:ss.SSS");
            if (decision.isTriggered())
            {
                resetCounter(device.getDeviceId(), rule.getRuleId(), "safe");
                long consecutive = incrementCounter(device.getDeviceId(), rule.getRuleId(), "trigger");
                int required = rule.getTriggerConsecutiveSamples() == null ? 1
                        : Math.max(1, rule.getTriggerConsecutiveSamples());
                if (open == null && consecutive >= required)
                {
                    ThunderAlert alert = new ThunderAlert();
                    alert.setAlertCode(code("ALT"));
                    alert.setStationId(device.getStationId());
                    alert.setStationName(device.getStationName());
                    alert.setDeviceId(device.getDeviceId());
                    alert.setDeviceName(device.getDeviceName());
                    alert.setRuleId(rule.getRuleId());
                    alert.setAlarmLevel(rule.getAlarmLevel());
                    alert.setLevelName(rule.getLevelName());
                    alert.setLevelColor(rule.getLevelColor());
                    alert.setAlarmType(decision.getAlarmType());
                    alert.setAlarmContent(buildContent(rule, observation, strikes, decision.getAlarmType(),
                            decision.getElectricFieldRate()));
                    alert.setRuleVersion(rule.getRuleVersion() == null ? 1 : rule.getRuleVersion());
                    alert.setRuleSnapshotJson(JSON.toJSONString(rule, "yyyy-MM-dd HH:mm:ss.SSS"));
                    alert.setEvidenceJson(evidenceJson);
                    alert.setLockVersion(0);
                    alert.setAlertStatus("ACTIVE");
                    alert.setFirstEventTime(event == null ? now : event.getEventTime());
                    alert.setActiveTime(now);
                    alert.setLastEventTime(now);
                    if (alertMapper.insertThunderAlert(alert) > 0)
                    {
                        // 若是新告警且该站点已有更低等级的活动告警，视为升级
                        boolean escalated = hasLowerLevelOpenAlert(
                                device.getStationId(), rule.getAlarmLevel(), rule.getRuleId());
                        outboxService.enqueue(escalated ? ThunderAlertEvent.Action.ESCALATE
                                : ThunderAlertEvent.Action.NEW, alert);
                    }
                }
                else if (open != null)
                {
                    open.setLastEventTime(now);
                    open.setAlarmContent(buildContent(rule, observation, strikes, decision.getAlarmType(),
                            decision.getElectricFieldRate()));
                    open.setEvidenceJson(evidenceJson);
                    if (alertMapper.touchThunderAlert(open) > 0)
                    {
                        outboxService.enqueue(ThunderAlertEvent.Action.UPDATE, open);
                    }
                }
            }
            else
            {
                resetCounter(device.getDeviceId(), rule.getRuleId(), "trigger");
                if (open != null && decision.isClearCandidate())
                {
                    long consecutive = incrementCounter(device.getDeviceId(), rule.getRuleId(), "safe");
                    int required = rule.getClearConsecutiveSamples() == null ? 3
                            : Math.max(1, rule.getClearConsecutiveSamples());
                    if (consecutive >= required)
                    {
                        Date clearTime = new Date();
                        open.setClearTime(clearTime);
                        open.setHandleRemark("雷击静默、电场恢复且连续安全样本满足要求，自动解除");
                        if (alertMapper.clearThunderAlert(open) > 0)
                        {
                            open.setAlertStatus("CLEARED");
                            open.setLockVersion(open.getLockVersion() + 1);
                            outboxService.enqueue(ThunderAlertEvent.Action.CLEAR, open);
                            resetCounter(device.getDeviceId(), rule.getRuleId(), "safe");
                        }
                    }
                }
                else
                {
                    resetCounter(device.getDeviceId(), rule.getRuleId(), "safe");
                }
            }
        }
    }

    /**
     * 在 Redis 中原子累加连续样本计数，支持多实例共同判定。
     * Redis 故障时对触发采取保守放行、对解除采取保守拒绝，避免因为基础设施故障漏警或过早解除。
     */
    private long incrementCounter(Long deviceId, Long ruleId, String kind)
    {
        try
        {
            String key = counterKey(deviceId, ruleId, kind);
            long ttl = Math.max(600, counterTtlSeconds);
            Long value = redisTemplate.execute(COUNTER_SCRIPT, java.util.List.of(key), String.valueOf(ttl));
            return value == null ? 0 : value;
        }
        catch (Exception exception)
        {
            log.error("雷暴连续样本计数不可用 deviceId={} ruleId={} kind={}",
                    deviceId, ruleId, kind, exception);
            return "trigger".equals(kind) ? Long.MAX_VALUE : 0;
        }
    }

    private void resetCounter(Long deviceId, Long ruleId, String kind)
    {
        try
        {
            redisTemplate.delete(counterKey(deviceId, ruleId, kind));
        }
        catch (Exception exception)
        {
            log.warn("重置雷暴连续样本计数失败 deviceId={} ruleId={} kind={}",
                    deviceId, ruleId, kind);
        }
    }

    private String counterKey(Long deviceId, Long ruleId, String kind)
    {
        return "thunder:alert:counter:" + deviceId + ":" + ruleId + ":" + kind;
    }

    /** 设备健康告警：心跳超时离线、运行故障。 */
    public void evaluateDeviceHealth()
    {
        List<ThunderDevice> devices = deviceMapper.selectThunderDeviceList(new ThunderDevice());
        Date now = new Date();
        for (ThunderDevice device : devices)
        {
            if (!"0".equals(device.getStatus())) continue; // 跳过停用设备
            if ("0".equals(device.getOnlineStatus()))
            {
                createOrTouchDeviceAlert(device, "DEVICE_OFFLINE", "设备超过阈值未收到心跳，判定离线", now);
            }
            else if ("FAULT".equals(device.getRunningStatus()))
            {
                createOrTouchDeviceAlert(device, "DEVICE_FAULT", "设备运行状态为故障", now);
            }
        }
    }

    private void createOrTouchDeviceAlert(ThunderDevice device, String type, String content, Date now)
    {
        ThunderAlert open = alertMapper.selectOpenDeviceAlert(device.getDeviceId(), type);
        if (open != null)
        {
            open.setLastEventTime(now);
            open.setAlarmContent(content);
            alertMapper.touchThunderAlert(open);
            outboxService.enqueue(ThunderAlertEvent.Action.UPDATE, open);
            return;
        }
        ThunderAlert alert = new ThunderAlert();
        alert.setAlertCode(code("DEV"));
        alert.setStationId(device.getStationId());
        alert.setStationName(device.getStationName());
        alert.setDeviceId(device.getDeviceId());
        alert.setDeviceName(device.getDeviceName());
        alert.setAlarmLevel(4);
        alert.setLevelName("设备故障");
        alert.setLevelColor("#B71C1C");
        alert.setAlarmType(type);
        alert.setAlarmContent(content);
        alert.setRuleVersion(1);
        alert.setLockVersion(0);
        alert.setAlertStatus("ACTIVE");
        alert.setFirstEventTime(now);
        alert.setActiveTime(now);
        alert.setLastEventTime(now);
        if (alertMapper.insertThunderAlert(alert) > 0)
        {
            outboxService.enqueue(ThunderAlertEvent.Action.NEW, alert);
        }
    }

    /**
     * 解除设备状态已经恢复的离线/故障告警，并在同一事务中写入可靠事件。
     * @return 成功解除的告警数量；并发事务已抢先处理的记录不计入
     */
    public int clearRecoveredDeviceAlerts()
    {
        int cleared = 0;
        for (ThunderAlert alert : alertMapper.selectRecoveredDeviceAlerts())
        {
            alert.setClearTime(new Date());
            alert.setHandleRemark("设备状态恢复正常，自动解除");
            if (alertMapper.clearThunderAlert(alert) > 0)
            {
                alert.setAlertStatus("CLEARED");
                alert.setLockVersion(alert.getLockVersion() + 1);
                outboxService.enqueue(ThunderAlertEvent.Action.CLEAR, alert);
                cleared++;
            }
        }
        return cleared;
    }

    private boolean hasLowerLevelOpenAlert(Long stationId, Integer alarmLevel, Long excludeRuleId)
    {
        List<ThunderAlert> alerts = alertMapper.selectActiveAlertsByStation(stationId);
        for (ThunderAlert alert : alerts)
        {
            if (alert.getAlarmLevel() != null && alarmLevel != null
                    && alert.getAlarmLevel() < alarmLevel
                    && (alert.getRuleId() == null || !alert.getRuleId().equals(excludeRuleId)))
            {
                return true;
            }
        }
        return false;
    }

    private String buildContent(ThunderAlertRule rule, ThunderObservation observation, int strikes,
            String type, BigDecimal electricFieldRate)
    {
        StringBuilder sb = new StringBuilder(rule.getLevelName()).append("：");
        if (observation.getNearestDistance() != null)
        {
            sb.append("距离 ").append(observation.getNearestDistance()).append(" km");
        }
        sb.append("，近窗雷击 ").append(strikes).append(" 次");
        if (observation.getElectricField() != null)
        {
            sb.append("，电场 ").append(observation.getElectricField()).append(" V/m");
        }
        if (electricFieldRate != null)
        {
            sb.append("，变化率 ").append(electricFieldRate).append(" V/m/s");
        }
        if ("LIGHTNING_DISTANCE_INNER".equals(type))
        {
            sb.append("（进入内圈，风险升级）");
        }
        return sb.toString();
    }

    /** 生成不依赖本机时钟或进程序号的告警业务编码。 */
    private static String code(String prefix)
    {
        return prefix + java.util.UUID.randomUUID().toString().replace("-", "");
    }
}
