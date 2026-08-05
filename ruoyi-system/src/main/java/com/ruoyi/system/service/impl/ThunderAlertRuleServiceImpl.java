package com.ruoyi.system.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.domain.ThunderAlertRule;
import com.ruoyi.system.mapper.ThunderAlertRuleMapper;
import com.ruoyi.system.service.IThunderAlertRuleService;
import com.ruoyi.system.service.validation.ThunderAlertRulePolicy;

/** 告警规则查询与受控写入服务。 */
@Service
public class ThunderAlertRuleServiceImpl implements IThunderAlertRuleService
{
    @Autowired
    private ThunderAlertRuleMapper mapper;
    @Autowired
    private ThunderAlertRulePolicy rulePolicy;
    @Override public ThunderAlertRule selectById(Long ruleId) { return mapper.selectThunderAlertRuleById(ruleId); }
    @Override public List<ThunderAlertRule> selectList(ThunderAlertRule rule) { return mapper.selectThunderAlertRuleList(rule); }
    /** 补齐默认值并验证后新增规则。 */
    @Override public int insert(ThunderAlertRule rule)
    {
        rulePolicy.prepareAndValidate(rule);
        return mapper.insertThunderAlertRule(rule);
    }
    /** 验证完整替换内容后更新规则，Mapper 同时递增规则版本。 */
    @Override public int update(ThunderAlertRule rule)
    {
        if (rule == null || rule.getRuleId() == null) throw new IllegalArgumentException("规则ID不能为空");
        rulePolicy.prepareAndValidate(rule);
        return mapper.updateThunderAlertRule(rule);
    }
}
