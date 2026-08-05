package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.ThunderLightningEvent;

public interface IThunderLightningEventService
{
    ThunderLightningEvent selectById(Long eventId);
    List<ThunderLightningEvent> selectList(ThunderLightningEvent event);
    List<ThunderLightningEvent> selectRecent(Long stationId, Integer minutes);
}
