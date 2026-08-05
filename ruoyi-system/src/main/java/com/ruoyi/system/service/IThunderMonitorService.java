package com.ruoyi.system.service;

import java.util.Map;

public interface IThunderMonitorService
{
    Map<String, Object> overview();
    Map<String, Object> events(Long stationId, Integer minutes);
    Map<String, Object> trend(Long deviceId, Integer minutes);
    Map<String, Object> allClear(Long stationId);
}
