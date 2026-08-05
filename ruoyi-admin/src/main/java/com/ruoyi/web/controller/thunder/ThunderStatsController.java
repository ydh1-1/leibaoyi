package com.ruoyi.web.controller.thunder;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.system.service.IThunderStatsService;

/**
 * 统计报表接口：历史雷电统计、幅值分布、雷电日、告警趋势。
 */
@RestController
@RequestMapping("/thunder/stats")
public class ThunderStatsController extends BaseController
{
    @Autowired private IThunderStatsService statsService;

    @PreAuthorize("@ss.hasPermi('thunder:event:list')")
    @GetMapping("/summary")
    public AjaxResult summary(@RequestParam(required = false) String beginTime,
            @RequestParam(required = false) String endTime,
            @RequestParam(required = false) Long stationId)
    {
        return success(statsService.summary(beginTime, endTime, stationId));
    }

    @PreAuthorize("@ss.hasPermi('thunder:event:list')")
    @GetMapping("/amplitude-distribution")
    public AjaxResult amplitudeDistribution(@RequestParam(required = false) String beginTime,
            @RequestParam(required = false) String endTime)
    {
        return success(statsService.amplitudeDistribution(beginTime, endTime));
    }

    @PreAuthorize("@ss.hasPermi('thunder:event:list')")
    @GetMapping("/daily-lightning")
    public AjaxResult dailyLightning(@RequestParam(required = false) String beginTime,
            @RequestParam(required = false) String endTime,
            @RequestParam(required = false) Long stationId)
    {
        return success(statsService.dailyLightning(beginTime, endTime, stationId));
    }

    @PreAuthorize("@ss.hasPermi('thunder:alert:list')")
    @GetMapping("/daily-alerts")
    public AjaxResult dailyAlerts(@RequestParam(required = false) String beginTime,
            @RequestParam(required = false) String endTime)
    {
        return success(statsService.dailyAlerts(beginTime, endTime));
    }

    @PreAuthorize("@ss.hasPermi('thunder:event:list')")
    @GetMapping("/field-stats")
    public AjaxResult fieldStats(@RequestParam Long deviceId,
            @RequestParam(required = false) String beginTime,
            @RequestParam(required = false) String endTime)
    {
        return success(statsService.fieldStats(deviceId, beginTime, endTime));
    }
}
