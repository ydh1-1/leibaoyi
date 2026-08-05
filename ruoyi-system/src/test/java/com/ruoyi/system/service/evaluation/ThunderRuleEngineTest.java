package com.ruoyi.system.service.evaluation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.math.BigDecimal;
import java.util.Date;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.ruoyi.system.domain.ThunderAlertRule;
import com.ruoyi.system.domain.ThunderObservation;

/** 验证纯规则引擎的触发、数据质量、时间窗口和解除迟滞边界。 */
class ThunderRuleEngineTest
{
    private ThunderRuleEngine engine;
    private ThunderAlertRule rule;

    @BeforeEach
    void setUp()
    {
        engine = new ThunderRuleEngine();
        rule = new ThunderAlertRule();
        rule.setInnerDistance(new BigDecimal("5"));
        rule.setOuterDistance(new BigDecimal("20"));
        rule.setStrikeCountThreshold(3);
        rule.setStatisticsWindowSeconds(60);
        rule.setElectricFieldThreshold(new BigDecimal("1000"));
        rule.setElectricFieldRateThreshold(new BigDecimal("10"));
        rule.setFieldClearRatio(new BigDecimal("0.80"));
        rule.setAllClearMinutes(30);
    }

    /** 10 秒内上升 150 V/m 应按 15 V/m/s 触发电场变化率告警。 */
    @Test
    void triggersOnElectricFieldRateWithinWindow()
    {
        long now = 1_800_000_000_000L;
        ThunderObservation previous = observation(now - 10_000, "100", "100", "A");
        ThunderObservation current = observation(now, "250", "100", "A");

        ThunderAlertDecision decision = engine.evaluate(rule,
                new ThunderEvaluationContext(current, previous, 0, null, false));

        assertTrue(decision.isTriggered());
        assertEquals("ELECTRIC_FIELD_RATE", decision.getAlarmType());
        assertEquals(new BigDecimal("15.00"), decision.getElectricFieldRate());
    }

    /** 超过规则统计窗口的旧样本不得参与变化率计算。 */
    @Test
    void ignoresStalePreviousSample()
    {
        long now = 1_800_000_000_000L;
        ThunderObservation previous = observation(now - 61_000, "0", "100", "A");
        ThunderObservation current = observation(now, "900", "100", "A");

        ThunderAlertDecision decision = engine.evaluate(rule,
                new ThunderEvaluationContext(current, previous, 0, null, false));

        assertFalse(decision.isTriggered());
        assertEquals(null, decision.getElectricFieldRate());
    }

    /** C 级无效质量样本即使距离进入内圈也不能触发生产告警。 */
    @Test
    void rejectsLowQualityTrigger()
    {
        ThunderObservation current = observation(1_800_000_000_000L, "0", "2", "C");

        ThunderAlertDecision decision = engine.evaluate(rule,
                new ThunderEvaluationContext(current, null, 0, null, false));

        assertFalse(decision.isTriggered());
        assertFalse((Boolean) decision.getEvidence().get("qualityAccepted"));
    }

    /** 告警解除必须同时满足 30 分钟静默和低于 80% 电场阈值。 */
    @Test
    void clearsOnlyAfterQuietPeriodAndHysteresis()
    {
        long now = 1_800_000_000_000L;
        ThunderObservation current = observation(now, "700", "100", "A");

        ThunderAlertDecision tooEarly = engine.evaluate(rule,
                new ThunderEvaluationContext(current, null, 0, new Date(now - 29 * 60_000L), true));
        ThunderAlertDecision safe = engine.evaluate(rule,
                new ThunderEvaluationContext(current, null, 0, new Date(now - 30 * 60_000L), true));

        assertFalse(tooEarly.isClearCandidate());
        assertTrue(safe.isClearCandidate());
    }

    private ThunderObservation observation(long time, String field, String distance, String quality)
    {
        ThunderObservation observation = new ThunderObservation();
        observation.setCollectTime(new Date(time));
        observation.setElectricField(new BigDecimal(field));
        observation.setNearestDistance(new BigDecimal(distance));
        observation.setQualityLevel(quality);
        return observation;
    }
}
