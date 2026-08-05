package com.ruoyi.web.controller.thunder;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.system.service.IThunderGisService;

/**
 * GIS 图层数据接口：为前端地图（高德/百度/Leaflet 等）提供站点、雷击点、告警图层。
 */
@RestController
@RequestMapping("/thunder/gis")
public class ThunderGisController extends BaseController
{
    @Autowired private IThunderGisService gisService;

    @PreAuthorize("@ss.hasPermi('thunder:monitor:view')")
    @GetMapping("/situation")
    public AjaxResult situation(@RequestParam(required = false, defaultValue = "30") Integer minutes)
    {
        return success(gisService.situation(minutes));
    }

    @PreAuthorize("@ss.hasPermi('thunder:event:list')")
    @GetMapping("/strike-points")
    public AjaxResult strikePoints(@RequestParam(required = false) Long stationId,
            @RequestParam(required = false) String beginTime,
            @RequestParam(required = false) String endTime,
            @RequestParam(required = false, defaultValue = "500") Integer limit)
    {
        return success(gisService.strikePoints(stationId, beginTime, endTime, limit));
    }
}
