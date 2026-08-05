package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.ThunderGovernanceRun;
import org.apache.ibatis.annotations.Param;

/** 持久化数据治理运行状态和已提交批次的累计影响。 */
public interface ThunderGovernanceRunMapper
{
    int insertRun(ThunderGovernanceRun run);

    int incrementObservationDeleted(@Param("runId") Long runId, @Param("rows") int rows);

    int incrementEventDeleted(@Param("runId") Long runId, @Param("rows") int rows);

    int incrementAlertDeleted(@Param("runId") Long runId, @Param("rows") int rows);

    int markSucceeded(ThunderGovernanceRun run);

    int markFailed(ThunderGovernanceRun run);

    List<ThunderGovernanceRun> selectRuns(ThunderGovernanceRun filter);
}
