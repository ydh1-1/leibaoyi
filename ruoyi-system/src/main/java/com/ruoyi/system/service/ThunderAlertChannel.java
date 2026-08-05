package com.ruoyi.system.service;

import com.ruoyi.system.domain.ThunderAlert;
import com.ruoyi.system.domain.ThunderAlertOutbox;

/**
 * 告警通知通道扩展点。
 * <p>实现必须使用 outboxId 作为幂等键；重复调用不得产生重复的持久化通知。</p>
 */
public interface ThunderAlertChannel
{
    String getChannelCode();
    void deliver(ThunderAlertOutbox outbox, ThunderAlert alert) throws Exception;
}
