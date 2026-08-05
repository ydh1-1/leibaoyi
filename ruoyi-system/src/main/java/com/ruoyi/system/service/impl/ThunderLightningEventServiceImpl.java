package com.ruoyi.system.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.domain.ThunderLightningEvent;
import com.ruoyi.system.mapper.ThunderLightningEventMapper;
import com.ruoyi.system.service.IThunderLightningEventService;

@Service
public class ThunderLightningEventServiceImpl implements IThunderLightningEventService
{
    @Autowired
    private ThunderLightningEventMapper mapper;
    @Override public ThunderLightningEvent selectById(Long eventId) { return mapper.selectThunderLightningEventById(eventId); }
    @Override public List<ThunderLightningEvent> selectList(ThunderLightningEvent event) { return mapper.selectThunderLightningEventList(event); }
    @Override public List<ThunderLightningEvent> selectRecent(Long stationId, Integer minutes)
    {
        return mapper.selectRecentEvents(stationId, minutes == null ? 30 : Math.max(1, Math.min(minutes, 1440)), 500);
    }
}
