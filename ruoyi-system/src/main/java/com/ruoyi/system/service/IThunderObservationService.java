package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.ThunderObservation;

public interface IThunderObservationService
{
    List<ThunderObservation> selectTrend(Long deviceId, Integer minutes);
}
