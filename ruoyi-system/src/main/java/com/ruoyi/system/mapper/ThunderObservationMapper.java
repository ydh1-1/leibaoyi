package com.ruoyi.system.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.ThunderObservation;
import com.ruoyi.system.domain.ThunderGovernanceBoundary;

public interface ThunderObservationMapper
{
    int insertThunderObservation(ThunderObservation observation);
    ThunderObservation selectLatestByDevice(Long deviceId);
    ThunderObservation selectLatestByStation(Long stationId);
    List<ThunderObservation> selectLatestForAllDevices();
    List<ThunderObservation> selectTrend(@Param("deviceId") Long deviceId, @Param("minutes") Integer minutes);

    /** 统计某设备在指定时间范围内的电场均值/最大/最小（用于趋势/分析）。 */
    Map<String, Object> selectFieldStats(@Param("deviceId") Long deviceId,
            @Param("beginTime") String beginTime, @Param("endTime") String endTime);

    /** 统计最近 N 分钟电场极值（用于微分告警上下文）。 */
    Map<String, Object> selectLatestField(@Param("deviceId") Long deviceId);

    /** 只读计算预览时可见的待清理行数与最大主键。 */
    ThunderGovernanceBoundary selectGovernanceBoundary(@Param("keepBefore") String keepBefore);

    /** 在预览高水位以内按主键顺序删除一批观测，返回本批提交行数。 */
    int deleteGovernanceBatch(@Param("keepBefore") String keepBefore, @Param("maxId") Long maxId,
            @Param("batchSize") int batchSize);

}
