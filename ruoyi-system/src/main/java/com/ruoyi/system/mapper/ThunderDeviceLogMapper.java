package com.ruoyi.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.ThunderDeviceLog;

public interface ThunderDeviceLogMapper
{
    ThunderDeviceLog selectThunderDeviceLogById(Long logId);
    List<ThunderDeviceLog> selectThunderDeviceLogList(ThunderDeviceLog deviceLog);
    List<ThunderDeviceLog> selectByDevice(@Param("deviceId") Long deviceId, @Param("limit") Integer limit);
    int insertThunderDeviceLog(ThunderDeviceLog deviceLog);
    int deleteThunderDeviceLogById(Long logId);
}
