package com.ruoyi.system.service.validation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import java.math.BigDecimal;
import jakarta.validation.Validation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import com.ruoyi.system.domain.ThunderAlertRule;

/** 验证规则默认值和不可执行配置的拒绝边界。 */
class ThunderAlertRulePolicyTest
{
    private ThunderAlertRulePolicy policy;

    @BeforeEach
    void setUp()
    {
        policy = new ThunderAlertRulePolicy();
        ReflectionTestUtils.setField(policy, "validator",
                Validation.buildDefaultValidatorFactory().getValidator());
    }

    @Test
    void appliesEnterpriseDefaults()
    {
        ThunderAlertRule rule = baseRule();
        policy.prepareAndValidate(rule);
        assertEquals(new BigDecimal("0.80"), rule.getFieldClearRatio());
        assertEquals(30, rule.getAllClearMinutes());
        assertEquals(3, rule.getClearConsecutiveSamples());
    }

    @Test
    void rejectsInvertedDistanceRings()
    {
        ThunderAlertRule rule = baseRule();
        rule.setInnerDistance(new BigDecimal("20"));
        rule.setOuterDistance(new BigDecimal("10"));
        assertThrows(IllegalArgumentException.class, () -> policy.prepareAndValidate(rule));
    }

    @Test
    void rejectsRuleWithoutTriggerCriterion()
    {
        ThunderAlertRule rule = baseRule();
        rule.setOuterDistance(null);
        assertThrows(IllegalArgumentException.class, () -> policy.prepareAndValidate(rule));
    }

    private ThunderAlertRule baseRule()
    {
        ThunderAlertRule rule = new ThunderAlertRule();
        rule.setRuleName("生产测试规则");
        rule.setAlarmLevel(2);
        rule.setOuterDistance(new BigDecimal("20"));
        rule.setStatisticsWindowSeconds(60);
        rule.setLevelName("橙色");
        rule.setLevelColor("#FF9800");
        return rule;
    }
}
