package com.ruoyi.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.ThunderAlertOutbox;

/** 告警 Outbox 的原子领取和状态更新接口。 */
public interface ThunderAlertOutboxMapper
{
    int insert(ThunderAlertOutbox outbox);
    List<ThunderAlertOutbox> selectReady(@Param("limit") int limit);
    int claim(@Param("outboxId") Long outboxId, @Param("workerId") String workerId);
    int markDelivered(@Param("outboxId") Long outboxId, @Param("workerId") String workerId);
    int scheduleRetry(@Param("outboxId") Long outboxId, @Param("workerId") String workerId,
            @Param("nextAttemptTime") java.util.Date nextAttemptTime,
            @Param("lastError") String lastError, @Param("nextStatus") String nextStatus);
    int recoverStale(@Param("staleSeconds") int staleSeconds, @Param("maxAttempts") int maxAttempts);
    List<ThunderAlertOutbox> selectList(ThunderAlertOutbox filter);
    int retryDead(@Param("outboxId") Long outboxId);
    int countByStatus(@Param("deliveryStatus") String deliveryStatus);
}
