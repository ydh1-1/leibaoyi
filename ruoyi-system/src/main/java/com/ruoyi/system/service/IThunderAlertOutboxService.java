package com.ruoyi.system.service;

import com.ruoyi.system.domain.ThunderAlert;
import com.ruoyi.system.event.ThunderAlertEvent;
import com.ruoyi.system.domain.ThunderAlertOutbox;
import java.util.List;

/** 在业务事务中记录告警事件，随后由后台任务可靠投递。 */
public interface IThunderAlertOutboxService
{
    void enqueue(ThunderAlertEvent.Action action, ThunderAlert alert);
    int dispatchReady();
    List<ThunderAlertOutbox> selectList(ThunderAlertOutbox filter);
    int retryDead(Long outboxId);
}
