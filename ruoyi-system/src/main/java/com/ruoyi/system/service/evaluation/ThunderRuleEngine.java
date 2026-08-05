package com.ruoyi.system.service.evaluation;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;
import com.ruoyi.system.domain.ThunderAlertRule;
import com.ruoyi.system.domain.ThunderObservation;

/**
 * 无数据库和消息副作用的雷暴规则计算核心。
 * <p>输入由调用方准备，输出只描述证据与候选动作；同一规则版本和上下文必定得到相同结果。</p>
 */
@Component
public class ThunderRuleEngine
{
    /**
     * 计算一次规则结果。
     * @param rule 已启用的规则快照
     * @param context 当前/上一有效样本、统计窗口雷击数和当前告警状态
     * @return 原始触发结果或满足解除前置条件的候选结果
     */
    public ThunderAlertDecision evaluate(ThunderAlertRule rule, ThunderEvaluationContext context)
    {
        ThunderObservation current = context.getCurrent();
        BigDecimal rate = fieldRate(current, context.getPrevious(), rule.getStatisticsWindowSeconds());
        boolean distanceOuter = lessOrEqual(current.getNearestDistance(), rule.getOuterDistance());
        boolean distanceInner = lessOrEqual(current.getNearestDistance(), rule.getInnerDistance());
        boolean frequency = rule.getStrikeCountThreshold() != null
                && context.getRecentStrikeCount() >= rule.getStrikeCountThreshold();
        boolean field = current.getElectricField() != null && rule.getElectricFieldThreshold() != null
                && current.getElectricField().abs().compareTo(rule.getElectricFieldThreshold()) >= 0;
        boolean fieldRate = rate != null && rule.getElectricFieldRateThreshold() != null
                && rate.compareTo(rule.getElectricFieldRateThreshold()) >= 0;
        boolean qualityAccepted = isQualityAccepted(current.getQualityLevel());
        boolean triggered = qualityAccepted && (distanceOuter || distanceInner || frequency || field || fieldRate);

        String type = distanceInner ? "LIGHTNING_DISTANCE_INNER"
                : distanceOuter ? "LIGHTNING_DISTANCE"
                : frequency ? "LIGHTNING_FREQUENCY"
                : fieldRate ? "ELECTRIC_FIELD_RATE" : "HIGH_ELECTRIC_FIELD";

        boolean clearCandidate = context.isAlertOpen() && qualityAccepted && !triggered
                && quietPeriodSatisfied(rule, current.getCollectTime(), context.getLastLightningTime())
                && fieldBelowClearThreshold(rule, current);

        Map<String, Object> evidence = new LinkedHashMap<>();
        evidence.put("collectTime", current.getCollectTime());
        evidence.put("qualityLevel", current.getQualityLevel());
        evidence.put("nearestDistance", current.getNearestDistance());
        evidence.put("recentStrikeCount", context.getRecentStrikeCount());
        evidence.put("electricField", current.getElectricField());
        evidence.put("electricFieldRate", rate);
        evidence.put("distanceTriggered", distanceOuter || distanceInner);
        evidence.put("frequencyTriggered", frequency);
        evidence.put("fieldTriggered", field);
        evidence.put("fieldRateTriggered", fieldRate);
        evidence.put("qualityAccepted", qualityAccepted);
        return new ThunderAlertDecision(triggered, clearCandidate, type, rate, evidence);
    }

    private BigDecimal fieldRate(ThunderObservation current, ThunderObservation previous, Integer maxWindowSeconds)
    {
        if (current == null || previous == null || current.getElectricField() == null
                || previous.getElectricField() == null || current.getCollectTime() == null
                || previous.getCollectTime() == null)
        {
            return null;
        }
        long deltaMillis = current.getCollectTime().getTime() - previous.getCollectTime().getTime();
        long maxMillis = (maxWindowSeconds == null ? 60L : Math.max(1, maxWindowSeconds)) * 1000L;
        if (deltaMillis <= 0 || deltaMillis > maxMillis) return null;
        return current.getElectricField().subtract(previous.getElectricField()).abs()
                .multiply(BigDecimal.valueOf(1000))
                .divide(BigDecimal.valueOf(deltaMillis), 2, RoundingMode.HALF_UP);
    }

    private boolean quietPeriodSatisfied(ThunderAlertRule rule, Date collectTime, Date lastLightningTime)
    {
        if (collectTime == null) return false;
        if (lastLightningTime == null) return true;
        long requiredMillis = (rule.getAllClearMinutes() == null ? 30L
                : Math.max(1, rule.getAllClearMinutes())) * 60_000L;
        return collectTime.getTime() - lastLightningTime.getTime() >= requiredMillis;
    }

    private boolean fieldBelowClearThreshold(ThunderAlertRule rule, ThunderObservation current)
    {
        if (current.getElectricField() == null || rule.getElectricFieldThreshold() == null) return true;
        BigDecimal ratio = rule.getFieldClearRatio() == null ? new BigDecimal("0.80") : rule.getFieldClearRatio();
        BigDecimal clearThreshold = rule.getElectricFieldThreshold().multiply(ratio);
        return current.getElectricField().abs().compareTo(clearThreshold) < 0;
    }

    private boolean isQualityAccepted(String quality)
    {
        return quality == null || quality.isBlank() || "A".equals(quality) || "B".equals(quality)
                || "UNKNOWN".equals(quality);
    }

    private boolean lessOrEqual(BigDecimal value, BigDecimal threshold)
    {
        return value != null && threshold != null && value.compareTo(threshold) <= 0;
    }
}
