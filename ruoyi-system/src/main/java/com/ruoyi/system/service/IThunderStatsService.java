package com.ruoyi.system.service;

import java.util.Map;

/**
 * 雷暴统计报表服务：历史统计、幅值分布、雷电日等分析接口。
 */
public interface IThunderStatsService
{
    /** 指定时间范围的整体统计汇总。 */
    Map<String, Object> summary(String beginTime, String endTime, Long stationId);

    /** 幅值分布直方图数据。 */
    Map<String, Object> amplitudeDistribution(String beginTime, String endTime);

    /** 按天统计雷击活动（雷电日）数据。 */
    Map<String, Object> dailyLightning(String beginTime, String endTime, Long stationId);

    /** 按天统计告警次数。 */
    Map<String, Object> dailyAlerts(String beginTime, String endTime);

    /** 某设备的电场统计。 */
    Map<String, Object> fieldStats(Long deviceId, String beginTime, String endTime);
}
