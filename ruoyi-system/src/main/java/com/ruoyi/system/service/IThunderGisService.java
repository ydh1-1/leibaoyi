package com.ruoyi.system.service;

import java.util.Map;

/**
 * GIS 图层数据服务：为前端地图叠加雷电点位、站点、告警等图层提供聚合数据。
 */
public interface IThunderGisService
{
    /** 地图态势数据：站点 + 雷击点 + 活跃告警图层。 */
    Map<String, Object> situation(Integer minutes);

    /** 指定站点的雷击点图层（用于历史回放/范围查询）。 */
    Map<String, Object> strikePoints(Long stationId, String beginTime, String endTime, Integer limit);
}
