package com.ruoyi.system.service.impl;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.domain.ThunderAlert;
import com.ruoyi.system.domain.ThunderLightningEvent;
import com.ruoyi.system.domain.ThunderStation;
import com.ruoyi.system.mapper.ThunderAlertMapper;
import com.ruoyi.system.mapper.ThunderLightningEventMapper;
import com.ruoyi.system.mapper.ThunderStationMapper;
import com.ruoyi.system.service.IThunderGisService;
import com.ruoyi.system.service.validation.ThunderQueryTimeRange;

/**
 * GIS 图层数据实现：将数据库中的站点/设备/雷击事件聚合为地图可直接消费的图层数据。
 */
@Service
public class ThunderGisServiceImpl implements IThunderGisService
{
    @Autowired private ThunderStationMapper stationMapper;
    @Autowired private ThunderLightningEventMapper eventMapper;
    @Autowired private ThunderAlertMapper alertMapper;
    @Autowired private ThunderQueryTimeRange timeRange;

    @Override
    public Map<String, Object> situation(Integer minutes)
    {
        int safeMinutes = minutes == null ? 30 : Math.max(1, Math.min(minutes, 1440));
        List<ThunderStation> stations = stationMapper.selectThunderStationList(new ThunderStation());
        List<ThunderAlert> activeAlerts = alertMapper.selectActiveAlerts();
        Map<Long, List<ThunderAlert>> alertsByStation = new java.util.HashMap<>();
        for (ThunderAlert alert : activeAlerts)
        {
            alertsByStation.computeIfAbsent(alert.getStationId(), key -> new ArrayList<>()).add(alert);
        }

        // 站点图层：经纬度 + 状态 + 最高告警等级
        List<Map<String, Object>> stationLayer = new ArrayList<>();
        for (ThunderStation station : stations)
        {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("stationId", station.getStationId());
            item.put("stationName", station.getStationName());
            item.put("longitude", station.getLongitude());
            item.put("latitude", station.getLatitude());
            item.put("status", station.getStatus());
            List<ThunderAlert> stationAlerts = alertsByStation.getOrDefault(station.getStationId(), List.of());
            item.put("highestAlarmLevel", stationAlerts.isEmpty() ? 0 : stationAlerts.get(0).getAlarmLevel());
            item.put("alerts", stationAlerts);
            stationLayer.add(item);
        }

        // 雷击点图层：时间窗内的雷击事件坐标
        List<ThunderLightningEvent> events = eventMapper.selectRecentEvents(null, safeMinutes, 500);
        List<Map<String, Object>> eventLayer = new ArrayList<>();
        for (ThunderLightningEvent event : events)
        {
            if (event.getStrikeLatitude() == null || event.getStrikeLongitude() == null) continue;
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("eventId", event.getEventId());
            item.put("eventTime", event.getEventTime());
            item.put("latitude", event.getStrikeLatitude());
            item.put("longitude", event.getStrikeLongitude());
            item.put("amplitude", event.getAmplitude());
            item.put("polarity", event.getPolarity());
            item.put("lightningType", event.getLightningType());
            eventLayer.add(item);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("minutes", safeMinutes);
        result.put("stations", stationLayer);
        result.put("strikePoints", eventLayer);
        result.put("activeAlerts", activeAlerts);
        return result;
    }

    @Override
    public Map<String, Object> strikePoints(Long stationId, String beginTime, String endTime, Integer limit)
    {
        int safeLimit = limit == null ? 500 : Math.max(1, Math.min(limit, 2000));
        String[] range = timeRange.resolve(beginTime, endTime);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("stationId", stationId);
        result.put("beginTime", range[0]);
        result.put("endTime", range[1]);
        List<ThunderLightningEvent> events = eventMapper.selectEventsByRange(
                stationId, range[0], range[1], safeLimit);
        List<Map<String, Object>> points = new ArrayList<>();
        for (ThunderLightningEvent event : events)
        {
            if (event.getStrikeLatitude() == null || event.getStrikeLongitude() == null) continue;
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("eventId", event.getEventId());
            item.put("eventTime", event.getEventTime());
            item.put("latitude", event.getStrikeLatitude());
            item.put("longitude", event.getStrikeLongitude());
            item.put("amplitude", event.getAmplitude());
            item.put("distanceKm", event.getDistanceKm());
            points.add(item);
        }
        result.put("points", points);
        return result;
    }
}
