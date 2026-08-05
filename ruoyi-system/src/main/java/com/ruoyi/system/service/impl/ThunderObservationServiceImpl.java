package com.ruoyi.system.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.domain.ThunderObservation;
import com.ruoyi.system.mapper.ThunderObservationMapper;
import com.ruoyi.system.service.IThunderObservationService;

@Service
public class ThunderObservationServiceImpl implements IThunderObservationService
{
    @Autowired
    private ThunderObservationMapper mapper;
    @Override public List<ThunderObservation> selectTrend(Long deviceId, Integer minutes)
    {
        int safeMinutes = minutes == null ? 30 : Math.max(1, Math.min(minutes, 1440));
        return mapper.selectTrend(deviceId, safeMinutes);
    }
}
