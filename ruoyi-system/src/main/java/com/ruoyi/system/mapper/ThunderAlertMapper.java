package com.ruoyi.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.ThunderAlert;
import com.ruoyi.system.domain.ThunderGovernanceBoundary;

public interface ThunderAlertMapper
{
    ThunderAlert selectThunderAlertById(Long alertId);
    List<ThunderAlert> selectThunderAlertList(ThunderAlert alert);
    List<ThunderAlert> selectActiveAlerts();
    List<ThunderAlert> selectActiveAlertsByStation(Long stationId);
    ThunderAlert selectOpenByStationRule(@Param("stationId") Long stationId, @Param("ruleId") Long ruleId);
    /** 查询某设备当前活动雷暴告警（距离/频次/电场类，不含设备故障类）。 */
    ThunderAlert selectOpenWeatherAlertByDevice(@Param("deviceId") Long deviceId);
    ThunderAlert selectOpenDeviceAlert(@Param("deviceId") Long deviceId, @Param("alarmType") String alarmType);
    int insertThunderAlert(ThunderAlert alert);
    int touchThunderAlert(ThunderAlert alert);
    int acknowledgeThunderAlert(ThunderAlert alert);
    /** 使用当前锁版本解除告警；返回 0 表示告警已被其他事务修改。 */
    int clearThunderAlert(ThunderAlert alert);
    /** 查询设备状态已经恢复但告警仍未解除的候选记录。 */
    List<ThunderAlert> selectRecoveredDeviceAlerts();
    int countActiveAlerts();
    Integer selectHighestAlarmLevel();

    /** 只读计算预览时可见的已解除待清理告警边界。 */
    ThunderGovernanceBoundary selectGovernanceBoundary(@Param("keepBefore") String keepBefore);

    /** 在预览高水位以内按主键顺序删除一批已解除告警。 */
    int deleteGovernanceBatch(@Param("keepBefore") String keepBefore, @Param("maxId") Long maxId,
            @Param("batchSize") int batchSize);

    /** 按天统计告警次数（用于告警趋势报表）。 */
    List<java.util.Map<String, Object>> selectDailyAlertStats(@Param("stationId") Long stationId,
            @Param("beginTime") String beginTime, @Param("endTime") String endTime);
}
