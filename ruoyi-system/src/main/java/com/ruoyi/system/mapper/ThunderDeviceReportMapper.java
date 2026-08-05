package com.ruoyi.system.mapper;

import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.ThunderDeviceReport;

/** 设备报文幂等台账访问接口。 */
public interface ThunderDeviceReportMapper
{
    ThunderDeviceReport selectByDeviceMessage(@Param("deviceId") Long deviceId,
            @Param("messageId") String messageId);
    Long selectMaxSequence(@Param("deviceId") Long deviceId);
    int insertProcessing(ThunderDeviceReport report);
    int markSucceeded(ThunderDeviceReport report);
    int markFailed(@Param("reportId") Long reportId, @Param("failureReason") String failureReason);
}
