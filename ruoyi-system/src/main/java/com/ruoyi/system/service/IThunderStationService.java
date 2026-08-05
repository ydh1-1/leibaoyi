package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.ThunderStation;

public interface IThunderStationService
{
    ThunderStation selectById(Long stationId);
    List<ThunderStation> selectList(ThunderStation station);
    int insert(ThunderStation station);
    int update(ThunderStation station);
    int delete(Long stationId);
}
