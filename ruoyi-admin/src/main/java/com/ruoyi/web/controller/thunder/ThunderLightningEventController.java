package com.ruoyi.web.controller.thunder;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.system.domain.ThunderLightningEvent;
import com.ruoyi.system.service.IThunderLightningEventService;

@RestController
@RequestMapping("/thunder/event")
public class ThunderLightningEventController extends BaseController
{
    @Autowired private IThunderLightningEventService service;

    @PreAuthorize("@ss.hasPermi('thunder:event:list')")
    @GetMapping("/list")
    public TableDataInfo list(ThunderLightningEvent event)
    {
        startPage();
        List<ThunderLightningEvent> list = service.selectList(event);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('thunder:event:query')")
    @GetMapping("/{eventId}")
    public AjaxResult getInfo(@PathVariable Long eventId) { return success(service.selectById(eventId)); }
}
