package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.ThunderDevice;

public interface IThunderDeviceService
{
    ThunderDevice selectById(Long deviceId);
    List<ThunderDevice> selectList(ThunderDevice device);
    int insert(ThunderDevice device);
    int update(ThunderDevice device);
}
