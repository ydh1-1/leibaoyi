package com.ruoyi.web.controller.thunder;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import jakarta.validation.Valid;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.domain.ThunderAlertRule;
import com.ruoyi.system.service.IThunderAlertRuleService;

@RestController
@RequestMapping("/thunder/rule")
public class ThunderAlertRuleController extends BaseController
{
    @Autowired private IThunderAlertRuleService service;

    @PreAuthorize("@ss.hasPermi('thunder:rule:list')")
    @GetMapping("/list")
    public TableDataInfo list(ThunderAlertRule rule)
    {
        startPage();
        List<ThunderAlertRule> list = service.selectList(rule);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('thunder:rule:query')")
    @GetMapping("/{ruleId}")
    public AjaxResult getInfo(@PathVariable Long ruleId) { return success(service.selectById(ruleId)); }

    @PreAuthorize("@ss.hasPermi('thunder:rule:add')")
    @Log(title = "雷暴告警规则", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Valid @RequestBody ThunderAlertRule rule) { return toAjax(service.insert(rule)); }

    @PreAuthorize("@ss.hasPermi('thunder:rule:edit')")
    @Log(title = "雷暴告警规则", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@Valid @RequestBody ThunderAlertRule rule) { return toAjax(service.update(rule)); }
}
