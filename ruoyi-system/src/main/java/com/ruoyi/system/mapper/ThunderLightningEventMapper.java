package com.ruoyi.system.mapper;

import java.util.Date;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.ThunderLightningEvent;
import com.ruoyi.system.domain.ThunderGovernanceBoundary;

public interface ThunderLightningEventMapper
{
    ThunderLightningEvent selectThunderLightningEventById(Long eventId);
    List<ThunderLightningEvent> selectThunderLightningEventList(ThunderLightningEvent event);
    List<ThunderLightningEvent> selectRecentEvents(@Param("stationId") Long stationId,
            @Param("minutes") Integer minutes, @Param("limit") Integer limit);
    List<ThunderLightningEvent> selectEventsByRange(@Param("stationId") Long stationId,
            @Param("beginTime") String beginTime, @Param("endTime") String endTime,
            @Param("limit") Integer limit);
    int countRecentEvents(@Param("stationId") Long stationId, @Param("deviceId") Long deviceId,
            @Param("seconds") Integer seconds, @Param("includeCloud") boolean includeCloud,
            @Param("referenceTime") Date referenceTime);
    Date selectLastEventTimeByStation(@Param("stationId") Long stationId,
            @Param("referenceTime") Date referenceTime);
    int insertThunderLightningEvent(ThunderLightningEvent event);

    /** 统计指定时间范围内的雷击总数（可带站点过滤）。 */
    long countByTime(@Param("stationId") Long stationId, @Param("beginTime") String beginTime,
            @Param("endTime") String endTime);

    /** 统计指定时间范围内的地闪数。 */
    long countGroundByTime(@Param("stationId") Long stationId, @Param("beginTime") String beginTime,
            @Param("endTime") String endTime);
    long countCloudByTime(@Param("stationId") Long stationId, @Param("beginTime") String beginTime,
            @Param("endTime") String endTime);
    long countUnknownTypeByTime(@Param("stationId") Long stationId, @Param("beginTime") String beginTime,
            @Param("endTime") String endTime);

    /** 按幅值区间分组统计（用于幅值分布直方图）。 */
    List<Map<String, Object>> selectAmplitudeDistribution(@Param("beginTime") String beginTime,
            @Param("endTime") String endTime);

    /** 按天统计雷击次数与最大幅值（雷电日活动统计）。 */
    List<Map<String, Object>> selectDailyLightningStats(@Param("stationId") Long stationId,
            @Param("beginTime") String beginTime, @Param("endTime") String endTime);

    /** 只读计算预览时可见的待清理行数与最大主键。 */
    ThunderGovernanceBoundary selectGovernanceBoundary(@Param("keepBefore") String keepBefore);

    /** 在预览高水位以内按主键顺序删除一批雷击事件。 */
    int deleteGovernanceBatch(@Param("keepBefore") String keepBefore, @Param("maxId") Long maxId,
            @Param("batchSize") int batchSize);
}
