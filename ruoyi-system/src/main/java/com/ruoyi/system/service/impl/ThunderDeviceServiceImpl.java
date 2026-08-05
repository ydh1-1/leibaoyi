package com.ruoyi.system.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.domain.ThunderDevice;
import com.ruoyi.system.mapper.ThunderDeviceMapper;
import com.ruoyi.system.mapper.ThunderStationMapper;
import com.ruoyi.system.domain.ThunderStation;
import com.ruoyi.system.service.IThunderDeviceService;

/** 雷暴设备管理服务；新设备在收到首个认证报文前保持离线。 */
@Service
public class ThunderDeviceServiceImpl implements IThunderDeviceService
{
    @Autowired
    private ThunderDeviceMapper mapper;
    @Autowired
    private ThunderStationMapper stationMapper;

    @Override public ThunderDevice selectById(Long deviceId) { return mapper.selectThunderDeviceById(deviceId); }
    @Override public List<ThunderDevice> selectList(ThunderDevice device) { return mapper.selectThunderDeviceList(device); }

    /** 新建设备前验证站点；设备只有收到首份有效报文后才转为在线。 */
    @Override
    public int insert(ThunderDevice device)
    {
        ensureActiveStation(device.getStationId());
        if (device.getOnlineStatus() == null) device.setOnlineStatus("0");
        if (device.getRunningStatus() == null) device.setRunningStatus("NORMAL");
        if (device.getStatus() == null) device.setStatus("0");
        return mapper.insertThunderDevice(device);
    }

    /** 更新前确认目标站点仍可用，避免写入逻辑孤儿设备。 */
    @Override public int update(ThunderDevice device)
    {
        if (device == null || device.getDeviceId() == null) throw new IllegalArgumentException("设备ID不能为空");
        ensureActiveStation(device.getStationId());
        return mapper.updateThunderDevice(device);
    }

    private void ensureActiveStation(Long stationId)
    {
        ThunderStation station = stationId == null ? null : stationMapper.selectThunderStationById(stationId);
        if (station == null || !"0".equals(station.getStatus()))
        {
            throw new IllegalArgumentException("设备所属站点不存在或已停用");
        }
    }
}
