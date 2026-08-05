package com.ruoyi.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.ThunderAlertLog;

public interface ThunderAlertLogMapper
{
    ThunderAlertLog selectThunderAlertLogById(Long logId);
    List<ThunderAlertLog> selectByAlert(@Param("alertId") Long alertId, @Param("limit") Integer limit);
    int insertThunderAlertLog(ThunderAlertLog alertLog);
    int deleteThunderAlertLogById(Long logId);
}
