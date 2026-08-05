package com.ruoyi.system.service;

import java.util.Map;
import java.util.List;
import com.ruoyi.system.domain.dto.ThunderGovernanceCleanRequest;
import com.ruoyi.system.domain.ThunderGovernanceRun;

/**
 * 数据治理服务：删除超过保留期的观测、事件和已解除告警，防止表无限膨胀。
 * <p>当前服务不负责归档；生产调用前必须确认备份和审批流程。</p>
 */
public interface IThunderDataGovernanceService
{
    /** 只读预览删除边界，并为当前操作人签发一次性确认令牌。 */
    Map<String, Object> preview(Long operatorUserId);

    /** 消费确认令牌并按预览冻结的边界分批清理。 */
    Map<String, Object> clean(ThunderGovernanceCleanRequest request, Long operatorUserId);

    /** 清理状态。 */
    Map<String, Object> status();

    /** 分页上下文由控制器提供，返回符合过滤条件的治理审计记录。 */
    List<ThunderGovernanceRun> selectRuns(ThunderGovernanceRun filter);
}
