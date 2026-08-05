package com.ruoyi.system.mapper;

import org.apache.ibatis.annotations.Param;

/** 每个 Outbox/通道的幂等投递台账。 */
public interface ThunderNotificationDeliveryMapper
{
    int insertProcessing(@Param("outboxId") Long outboxId, @Param("channelCode") String channelCode);
    int markSucceeded(@Param("outboxId") Long outboxId, @Param("channelCode") String channelCode);
}
