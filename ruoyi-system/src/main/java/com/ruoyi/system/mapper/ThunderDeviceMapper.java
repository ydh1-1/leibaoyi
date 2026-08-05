package com.ruoyi.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.ThunderDevice;

public interface ThunderDeviceMapper
{
    ThunderDevice selectThunderDeviceById(Long deviceId);
    /** 在接入事务中锁定单个设备，保证该设备报文按 sequence 串行处理。 */
    ThunderDevice selectThunderDeviceByIdForUpdate(Long deviceId);
    List<ThunderDevice> selectThunderDeviceList(ThunderDevice device);
    List<ThunderDevice> selectSimulationDevices();
    /** 查询某站点下启用且为主角色的设备（V1 单机场单设备）。 */
    ThunderDevice selectPrimaryByStation(Long stationId);
    int insertThunderDevice(ThunderDevice device);
    int updateThunderDevice(ThunderDevice device);
    int updateHeartbeat(@Param("deviceId") Long deviceId);
    int incrementReceiveCount(@Param("deviceId") Long deviceId);
    int updateOnlineState(@Param("deviceId") Long deviceId, @Param("onlineStatus") String onlineStatus,
            @Param("runningStatus") String runningStatus);
    int markHeartbeatTimeoutOffline(@Param("timeoutSeconds") long timeoutSeconds);
    int countDevices();
    int countOnlineDevices();
    int countFaultDevices();
}
