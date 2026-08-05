package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.ThunderStation;

public interface ThunderStationMapper
{
    ThunderStation selectThunderStationById(Long stationId);
    List<ThunderStation> selectThunderStationList(ThunderStation station);
    List<ThunderStation> selectEnabledByAirport(Long airportId);
    int insertThunderStation(ThunderStation station);
    int updateThunderStation(ThunderStation station);
    int countStationDependencies(Long stationId);
    int deleteThunderStationById(Long stationId);
    int countEnabledStations();
}
