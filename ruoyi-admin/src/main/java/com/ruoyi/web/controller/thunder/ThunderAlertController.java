package com.ruoyi.web.controller.thunder;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import jakarta.validation.Valid;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.domain.ThunderAlert;
import com.ruoyi.system.domain.dto.ThunderAlertAcknowledgeRequest;
import com.ruoyi.system.service.IThunderAlertService;

@RestController
@RequestMapping("/thunder/alert")
public class ThunderAlertController extends BaseController
{
    @Autowired private IThunderAlertService service;

    @PreAuthorize("@ss.hasPermi('thunder:alert:list')")
    @GetMapping("/list")
    public TableDataInfo list(ThunderAlert alert)
    {
        startPage();
        List<ThunderAlert> list = service.selectList(alert);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('thunder:alert:query')")
    @GetMapping("/{alertId}")
    public AjaxResult getInfo(@PathVariable Long alertId) { return success(service.selectById(alertId)); }

    @PreAuthorize("@ss.hasPermi('thunder:alert:acknowledge')")
    @Log(title = "雷暴告警确认", businessType = BusinessType.UPDATE)
    @PostMapping("/{alertId}/acknowledge")
    public AjaxResult acknowledge(@PathVariable Long alertId,
            @Valid @RequestBody(required = false) ThunderAlertAcknowledgeRequest body)
    {
        String remark = body == null ? null : body.getHandleRemark();
        int rows = service.acknowledge(alertId, getUsername(), remark);
        return rows > 0 ? success("告警已确认，危险状态仍由系统自动解除") : error("仅ACTIVE告警可以确认");
    }
}
