package com.ruoyi.system.service.impl;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.mapper.ThunderAlertMapper;
import com.ruoyi.system.mapper.ThunderLightningEventMapper;
import com.ruoyi.system.mapper.ThunderObservationMapper;
import com.ruoyi.system.service.IThunderStatsService;
import com.ruoyi.system.service.validation.ThunderQueryTimeRange;

/**
 * 统计报表实现：默认统计近 30 天，可按 beginTime/endTime（yyyy-MM-dd）过滤。
 */
@Service
public class ThunderStatsServiceImpl implements IThunderStatsService
{
    @Autowired private ThunderLightningEventMapper eventMapper;
    @Autowired private ThunderObservationMapper observationMapper;
    @Autowired private ThunderAlertMapper alertMapper;
    @Autowired private ThunderQueryTimeRange timeRange;

    @Override
    public Map<String, Object> summary(String beginTime, String endTime, Long stationId)
    {
        String[] range = timeRange.resolve(beginTime, endTime);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("beginTime", range[0]);
        result.put("endTime", range[1]);
        long total = eventMapper.countByTime(stationId, range[0], range[1]);
        result.put("lightningCount", total);
        result.put("groundCount", eventMapper.countGroundByTime(stationId, range[0], range[1]));
        result.put("cloudCount", eventMapper.countCloudByTime(stationId, range[0], range[1]));
        result.put("unknownTypeCount", eventMapper.countUnknownTypeByTime(stationId, range[0], range[1]));
        List<Map<String, Object>> daily = eventMapper.selectDailyLightningStats(stationId, range[0], range[1]);
        long thunderDays = daily.size();
        result.put("thunderDays", thunderDays);
        result.put("alertCount", alertMapper.selectDailyAlertStats(stationId, range[0], range[1]).stream()
                .mapToLong(m -> ((Number) m.get("alertCount")).longValue()).sum());
        result.put("maxAmplitude", daily.stream()
                .mapToDouble(m -> ((Number) m.get("maxAmplitude")).doubleValue())
                .max().orElse(0));
        return result;
    }

    @Override
    public Map<String, Object> amplitudeDistribution(String beginTime, String endTime)
    {
        String[] range = timeRange.resolve(beginTime, endTime);
        Map<String, Object> result = new LinkedHashMap<>();
        List<Map<String, Object>> dist = eventMapper.selectAmplitudeDistribution(range[0], range[1]);
        result.put("beginTime", range[0]);
        result.put("endTime", range[1]);
        result.put("distribution", dist);
        return result;
    }

    @Override
    public Map<String, Object> dailyLightning(String beginTime, String endTime, Long stationId)
    {
        String[] range = timeRange.resolve(beginTime, endTime);
        Map<String, Object> result = new LinkedHashMap<>();
        List<Map<String, Object>> daily = eventMapper.selectDailyLightningStats(stationId, range[0], range[1]);
        long thunderDays = daily.size();
        result.put("beginTime", range[0]);
        result.put("endTime", range[1]);
        result.put("thunderDays", thunderDays);
        result.put("daily", daily);
        return result;
    }

    @Override
    public Map<String, Object> dailyAlerts(String beginTime, String endTime)
    {
        String[] range = timeRange.resolve(beginTime, endTime);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("beginTime", range[0]);
        result.put("endTime", range[1]);
        result.put("daily", alertMapper.selectDailyAlertStats(null, range[0], range[1]));
        return result;
    }

    @Override
    public Map<String, Object> fieldStats(Long deviceId, String beginTime, String endTime)
    {
        String[] range = timeRange.resolve(beginTime, endTime);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("deviceId", deviceId);
        result.put("beginTime", range[0]);
        result.put("endTime", range[1]);
        result.putAll(observationMapper.selectFieldStats(deviceId, range[0], range[1]));
        return result;
    }

}
