package com.ruoyi.system.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.domain.ThunderStation;
import com.ruoyi.system.mapper.ThunderStationMapper;
import com.ruoyi.system.service.IThunderStationService;

@Service
public class ThunderStationServiceImpl implements IThunderStationService
{
    @Autowired
    private ThunderStationMapper mapper;

    @Override public ThunderStation selectById(Long stationId) { return mapper.selectThunderStationById(stationId); }
    @Override public List<ThunderStation> selectList(ThunderStation station) { return mapper.selectThunderStationList(station); }
    @Override public int insert(ThunderStation station) { return mapper.insertThunderStation(station); }
    @Override public int update(ThunderStation station) { return mapper.updateThunderStation(station); }

    @Override
    @Transactional
    public int delete(Long stationId)
    {
        ThunderStation station = mapper.selectThunderStationById(stationId);
        if (station == null)
        {
            throw new ServiceException("监测站不存在或已删除");
        }
        if (mapper.countStationDependencies(stationId) > 0)
        {
            throw new ServiceException(String.format("站点【%s】存在关联设备、雷击、观测或告警记录，不能删除", station.getStationName()));
        }
        int rows = mapper.deleteThunderStationById(stationId);
        if (rows == 0)
        {
            throw new ServiceException("站点关联数据发生变化，安全删除已取消，请刷新后重试");
        }
        return rows;
    }
}
