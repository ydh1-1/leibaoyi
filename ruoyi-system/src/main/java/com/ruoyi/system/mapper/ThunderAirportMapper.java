package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.ThunderAirport;

public interface ThunderAirportMapper
{
    ThunderAirport selectThunderAirportById(Long airportId);
    List<ThunderAirport> selectThunderAirportList(ThunderAirport airport);
    int insertThunderAirport(ThunderAirport airport);
    int updateThunderAirport(ThunderAirport airport);
    int deleteThunderAirportById(Long airportId);
}
