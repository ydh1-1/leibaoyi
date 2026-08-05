package com.ruoyi.system.service.impl;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.domain.ThunderAlert;
import com.ruoyi.system.domain.ThunderDevice;
import com.ruoyi.system.domain.ThunderLightningEvent;
import com.ruoyi.system.domain.ThunderObservation;
import com.ruoyi.system.domain.ThunderStation;
import com.ruoyi.system.mapper.ThunderAlertMapper;
import com.ruoyi.system.mapper.ThunderDeviceMapper;
import com.ruoyi.system.mapper.ThunderLightningEventMapper;
import com.ruoyi.system.mapper.ThunderObservationMapper;
import com.ruoyi.system.mapper.ThunderStationMapper;
import com.ruoyi.system.service.IThunderMonitorService;
import com.ruoyi.system.service.ThunderDataSource;

@Service
public class ThunderMonitorServiceImpl implements IThunderMonitorService
{
    @Autowired private ThunderStationMapper stationMapper;
    @Autowired private ThunderDeviceMapper deviceMapper;
    @Autowired private ThunderObservationMapper observationMapper;
    @Autowired private ThunderLightningEventMapper eventMapper;
    @Autowired private ThunderAlertMapper alertMapper;
    @Autowired(required = false)
    private java.util.List<ThunderDataSource> dataSources;

    @Override
    public Map<String, Object> overview()
    {
        List<ThunderStation> stations = stationMapper.selectThunderStationList(new ThunderStation());
        List<ThunderDevice> devices = deviceMapper.selectThunderDeviceList(new ThunderDevice());
        List<ThunderObservation> observations = observationMapper.selectLatestForAllDevices();
        List<ThunderAlert> alerts = alertMapper.selectActiveAlerts();

        // 一次性建立站点/设备的活跃告警映射，避免 N+1
        Map<Long, List<ThunderAlert>> alertsByStation = groupAlertsByStation(alerts);
        Map<Long, ThunderObservation> observationByDevice = new HashMap<>();
        Map<Long, ThunderObservation> observationByStation = new HashMap<>();
        for (ThunderObservation observation : observations)
        {
            observationByDevice.put(observation.getDeviceId(), observation);
            ThunderObservation stationLatest = observationByStation.get(observation.getStationId());
            if (stationLatest == null || observation.getCollectTime().after(stationLatest.getCollectTime()))
            {
                observationByStation.put(observation.getStationId(), observation);
            }
        }

        List<Map<String, Object>> deviceValues = new ArrayList<>();
        for (ThunderDevice device : devices)
        {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("device", device);
            item.put("observation", observationByDevice.get(device.getDeviceId()));
            deviceValues.add(item);
        }
        List<Map<String, Object>> stationStates = new ArrayList<>();
        for (ThunderStation station : stations)
        {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("station", station);
            List<ThunderAlert> stationAlerts = alertsByStation.getOrDefault(station.getStationId(), List.of());
            item.put("alerts", stationAlerts);
            item.put("highestAlarmLevel", stationAlerts.isEmpty() ? 0
                    : stationAlerts.stream().mapToInt(ThunderAlert::getAlarmLevel).max().orElse(0));
            item.put("latestObservation", observationByStation.get(station.getStationId()));
            stationStates.add(item);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("simulation", isSimulationActive());
        result.put("disclaimer", isSimulationActive() ? "当前为模拟数据，不作为实际安全决策依据" : null);
        result.put("stationCount", stationMapper.countEnabledStations());
        result.put("deviceCount", deviceMapper.countDevices());
        result.put("onlineCount", deviceMapper.countOnlineDevices());
        result.put("faultCount", deviceMapper.countFaultDevices());
        result.put("activeAlertCount", alertMapper.countActiveAlerts());
        result.put("highestAlarmLevel", alertMapper.selectHighestAlarmLevel());
        result.put("stationStates", stationStates);
        result.put("deviceValues", deviceValues);
        result.put("recentEvents", eventMapper.selectRecentEvents(null, 30, 100));
        result.put("activeAlerts", alerts);
        return result;
    }

    /** 将活动告警按站点分组（一次查询，消除 N+1）。 */
    private Map<Long, List<ThunderAlert>> groupAlertsByStation(List<ThunderAlert> alerts)
    {
        Map<Long, List<ThunderAlert>> grouped = new HashMap<>();
        for (ThunderAlert alert : alerts)
        {
            grouped.computeIfAbsent(alert.getStationId(), k -> new ArrayList<>()).add(alert);
        }
        return grouped;
    }

    /** 是否有启用的模拟数据源。 */
    private boolean isSimulationActive()
    {
        if (dataSources == null) return false;
        for (ThunderDataSource source : dataSources)
        {
            if (source.getType() == com.ruoyi.system.domain.ThunderDataSourceType.SIMULATION
                    && source.isEnabled())
            {
                return true;
            }
        }
        return false;
    }

    @Override
    public Map<String, Object> events(Long stationId, Integer minutes)
    {
        int safeMinutes = minutes == null ? 30 : Math.max(1, Math.min(minutes, 1440));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("stationId", stationId);
        result.put("minutes", safeMinutes);
        result.put("events", eventMapper.selectRecentEvents(stationId, safeMinutes, 500));
        return result;
    }

    @Override
    public Map<String, Object> trend(Long deviceId, Integer minutes)
    {
        int safeMinutes = minutes == null ? 30 : Math.max(1, Math.min(minutes, 1440));
        List<ThunderObservation> observations = observationMapper.selectTrend(deviceId, safeMinutes);
        List<Date> timeList = new ArrayList<>();
        List<Object> electricFieldList = new ArrayList<>();
        List<Integer> strikeCountList = new ArrayList<>();
        List<Object> nearestDistanceList = new ArrayList<>();
        for (ThunderObservation observation : observations)
        {
            timeList.add(observation.getCollectTime());
            electricFieldList.add(observation.getElectricField());
            strikeCountList.add(observation.getStrikeCount1min());
            nearestDistanceList.add(observation.getNearestDistance());
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("timeList", timeList);
        result.put("electricFieldList", electricFieldList);
        result.put("strikeCountList", strikeCountList);
        result.put("nearestDistanceList", nearestDistanceList);
        return result;
    }

    @Override
    public Map<String, Object> allClear(Long stationId)
    {
        List<ThunderAlert> alerts = alertMapper.selectActiveAlertsByStation(stationId);
        Date lastEventTime = eventMapper.selectLastEventTimeByStation(stationId, new Date());
        long remainingSeconds = 0;
        for (ThunderAlert alert : alerts)
        {
            if (alert.getAllClearRemainingSeconds() != null)
            {
                remainingSeconds = Math.max(remainingSeconds, alert.getAllClearRemainingSeconds());
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("hasActiveAlert", !alerts.isEmpty());
        result.put("lastLightningTime", lastEventTime);
        result.put("estimatedAllClearTime", alerts.isEmpty() ? null : new Date(System.currentTimeMillis() + remainingSeconds * 1000));
        result.put("remainingSeconds", remainingSeconds);
        return result;
    }
}
