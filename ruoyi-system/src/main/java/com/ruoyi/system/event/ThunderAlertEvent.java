package com.ruoyi.system.event;

import com.ruoyi.system.domain.ThunderAlert;

/**
 * 雷暴告警领域事件。
 * <p>告警状态变化（新建/升级/更新/解除）时由数据接入与告警判定服务发布，
 * ruoyi-admin 侧监听后执行 WebSocket 实时推送、站内信通知等副作用。</p>
 */
public class ThunderAlertEvent
{
    public enum Action
    {
        /** 新告警产生 */
        NEW,
        /** 告警升级（触发更高级规则） */
        ESCALATE,
        /** 告警已由值班人员确认，但危险状态仍然有效 */
        ACKNOWLEDGE,
        /** 告警持续更新（touch） */
        UPDATE,
        /** 告警解除 */
        CLEAR
    }

    private final Action action;
    private final ThunderAlert alert;

    public ThunderAlertEvent(Action action, ThunderAlert alert)
    {
        this.action = action;
        this.alert = alert;
    }

    public Action getAction() { return action; }
    public ThunderAlert getAlert() { return alert; }
}
