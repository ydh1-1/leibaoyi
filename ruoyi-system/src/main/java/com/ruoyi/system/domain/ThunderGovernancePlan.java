package com.ruoyi.system.domain;

import java.util.Date;

/**
 * 一次数据治理预览形成的不可扩张计划，保存截止时间、行数和各表高水位主键。
 * 计划存入 Redis 并与操作人绑定，执行时只能消费一次。
 */
public class ThunderGovernancePlan
{
    private Long operatorUserId;
    private String observationBefore;
    private String eventBefore;
    private String alertBefore;
    private ThunderGovernanceBoundary observation;
    private ThunderGovernanceBoundary event;
    private ThunderGovernanceBoundary clearedAlert;
    private Date previewedAt;

    public Long getOperatorUserId() { return operatorUserId; }
    public void setOperatorUserId(Long operatorUserId) { this.operatorUserId = operatorUserId; }
    public String getObservationBefore() { return observationBefore; }
    public void setObservationBefore(String observationBefore) { this.observationBefore = observationBefore; }
    public String getEventBefore() { return eventBefore; }
    public void setEventBefore(String eventBefore) { this.eventBefore = eventBefore; }
    public String getAlertBefore() { return alertBefore; }
    public void setAlertBefore(String alertBefore) { this.alertBefore = alertBefore; }
    public ThunderGovernanceBoundary getObservation() { return observation; }
    public void setObservation(ThunderGovernanceBoundary observation) { this.observation = observation; }
    public ThunderGovernanceBoundary getEvent() { return event; }
    public void setEvent(ThunderGovernanceBoundary event) { this.event = event; }
    public ThunderGovernanceBoundary getClearedAlert() { return clearedAlert; }
    public void setClearedAlert(ThunderGovernanceBoundary clearedAlert) { this.clearedAlert = clearedAlert; }
    public Date getPreviewedAt() { return previewedAt; }
    public void setPreviewedAt(Date previewedAt) { this.previewedAt = previewedAt; }
}
