package com.ruoyi.system.service.governance;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.domain.ThunderGovernanceRun;
import com.ruoyi.system.mapper.ThunderGovernanceRunMapper;

/**
 * 以独立短事务写入治理审计，使业务批次失败或进程中断时仍能保留最近一次已提交进度。
 */
@Service
public class ThunderGovernanceAuditService
{
    @Autowired private ThunderGovernanceRunMapper runMapper;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void start(ThunderGovernanceRun run)
    {
        if (runMapper.insertRun(run) != 1)
        {
            throw new ServiceException("无法创建数据治理审计记录，未执行删除");
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void succeed(ThunderGovernanceRun run)
    {
        if (runMapper.markSucceeded(run) != 1)
        {
            throw new ServiceException("无法完成数据治理审计记录");
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void fail(ThunderGovernanceRun run)
    {
        runMapper.markFailed(run);
    }
}
