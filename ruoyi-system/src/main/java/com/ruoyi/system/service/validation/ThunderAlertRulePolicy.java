package com.ruoyi.system.service.validation;

import java.math.BigDecimal;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import com.ruoyi.system.domain.ThunderAlertRule;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

/** 告警规则的默认值与跨字段安全约束，供所有写入路径统一调用。 */
@Component
public class ThunderAlertRulePolicy
{
    @Autowired private Validator validator;

    /**
     * 补齐稳定默认值并验证规则可执行性。
     * @param rule 即将新增或更新的规则
     * @throws IllegalArgumentException 字段越界、无触发判据或距离圈层倒置时抛出
     */
    public void prepareAndValidate(ThunderAlertRule rule)
    {
        if (rule == null) throw new IllegalArgumentException("告警规则不能为空");
        if (rule.getFieldClearRatio() == null) rule.setFieldClearRatio(new BigDecimal("0.80"));
        if (rule.getTriggerConsecutiveSamples() == null) rule.setTriggerConsecutiveSamples(1);
        if (rule.getClearConsecutiveSamples() == null) rule.setClearConsecutiveSamples(3);
        if (rule.getRuleVersion() == null) rule.setRuleVersion(1);
        if (rule.getAllClearMinutes() == null) rule.setAllClearMinutes(30);
        if (rule.getIncludeCloudLightning() == null) rule.setIncludeCloudLightning("1");
        if (rule.getEnabled() == null) rule.setEnabled("1");
        if (rule.getSortOrder() == null) rule.setSortOrder(0);

        Set<ConstraintViolation<ThunderAlertRule>> violations = validator.validate(rule);
        if (!violations.isEmpty())
        {
            String details = violations.stream().map(v -> v.getPropertyPath() + " " + v.getMessage())
                    .sorted().collect(Collectors.joining("; "));
            throw new IllegalArgumentException("告警规则参数不合法: " + details);
        }
        if (rule.getInnerDistance() != null && rule.getOuterDistance() != null
                && rule.getInnerDistance().compareTo(rule.getOuterDistance()) > 0)
        {
            throw new IllegalArgumentException("内圈距离不能大于外圈距离");
        }
        if (rule.getInnerDistance() == null && rule.getOuterDistance() == null
                && rule.getStrikeCountThreshold() == null && rule.getElectricFieldThreshold() == null
                && rule.getElectricFieldRateThreshold() == null)
        {
            throw new IllegalArgumentException("告警规则至少需要一个触发判据");
        }
    }
}
