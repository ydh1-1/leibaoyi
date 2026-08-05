package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.ThunderAlertRule;

public interface ThunderAlertRuleMapper
{
    ThunderAlertRule selectThunderAlertRuleById(Long ruleId);
    List<ThunderAlertRule> selectThunderAlertRuleList(ThunderAlertRule rule);
    List<ThunderAlertRule> selectEnabledRules();
    List<ThunderAlertRule> selectEnabledRulesIncludeDisabled();
    int insertThunderAlertRule(ThunderAlertRule rule);
    int updateThunderAlertRule(ThunderAlertRule rule);
}
