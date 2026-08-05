package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.ThunderAlertRule;

public interface IThunderAlertRuleService
{
    ThunderAlertRule selectById(Long ruleId);
    List<ThunderAlertRule> selectList(ThunderAlertRule rule);
    int insert(ThunderAlertRule rule);
    int update(ThunderAlertRule rule);
}
