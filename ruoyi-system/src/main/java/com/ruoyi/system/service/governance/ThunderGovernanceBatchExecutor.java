package com.ruoyi.system.service.governance;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.system.mapper.ThunderAlertMapper;
import com.ruoyi.system.mapper.ThunderLightningEventMapper;
import com.ruoyi.system.mapper.ThunderObservationMapper;
import com.ruoyi.system.mapper.ThunderGovernanceRunMapper;
import com.ruoyi.common.exception.ServiceException;

/**
 * 数据治理小批次事务执行器。
 * 每次公开方法只提交一张表的一小批删除，避免单个长事务长期持锁或撑大回滚日志。
 */
@Service
public class ThunderGovernanceBatchExecutor
{
    @Autowired private ThunderObservationMapper observationMapper;
    @Autowired private ThunderLightningEventMapper eventMapper;
    @Autowired private ThunderAlertMapper alertMapper;
    @Autowired private ThunderGovernanceRunMapper runMapper;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public int deleteObservationBatch(Long runId, String keepBefore, Long maxId, int batchSize)
    {
        int rows = observationMapper.deleteGovernanceBatch(keepBefore, maxId, batchSize);
        requireAuditUpdate(runMapper.incrementObservationDeleted(runId, rows));
        return rows;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public int deleteEventBatch(Long runId, String keepBefore, Long maxId, int batchSize)
    {
        int rows = eventMapper.deleteGovernanceBatch(keepBefore, maxId, batchSize);
        requireAuditUpdate(runMapper.incrementEventDeleted(runId, rows));
        return rows;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public int deleteAlertBatch(Long runId, String keepBefore, Long maxId, int batchSize)
    {
        int rows = alertMapper.deleteGovernanceBatch(keepBefore, maxId, batchSize);
        requireAuditUpdate(runMapper.incrementAlertDeleted(runId, rows));
        return rows;
    }

    /** 审计行不存在或状态已结束时抛错，使同一事务中的本批删除回滚。 */
    private void requireAuditUpdate(int updated)
    {
        if (updated != 1)
        {
            throw new ServiceException("无法原子记录数据治理批次，已回滚本批删除");
        }
    }
}
