package com.ruoyi.system.domain;

import java.util.Date;

/**
 * 告警可靠投递 Outbox 记录。
 * <p>记录与告警状态在同一数据库事务中写入，后台投递器按幂等 outboxId 重试。</p>
 */
public class ThunderAlertOutbox
{
    private Long outboxId;
    private Long alertId;
    private String eventAction;
    private String payloadJson;
    private String deliveryStatus;
    private Integer attemptCount;
    private Date nextAttemptTime;
    private String lockedBy;
    private Date lockedAt;
    private String lastError;
    private Date createTime;
    private Date deliveredTime;

    public Long getOutboxId() { return outboxId; }
    public void setOutboxId(Long outboxId) { this.outboxId = outboxId; }
    public Long getAlertId() { return alertId; }
    public void setAlertId(Long alertId) { this.alertId = alertId; }
    public String getEventAction() { return eventAction; }
    public void setEventAction(String eventAction) { this.eventAction = eventAction; }
    public String getPayloadJson() { return payloadJson; }
    public void setPayloadJson(String payloadJson) { this.payloadJson = payloadJson; }
    public String getDeliveryStatus() { return deliveryStatus; }
    public void setDeliveryStatus(String deliveryStatus) { this.deliveryStatus = deliveryStatus; }
    public Integer getAttemptCount() { return attemptCount; }
    public void setAttemptCount(Integer attemptCount) { this.attemptCount = attemptCount; }
    public Date getNextAttemptTime() { return nextAttemptTime; }
    public void setNextAttemptTime(Date nextAttemptTime) { this.nextAttemptTime = nextAttemptTime; }
    public String getLockedBy() { return lockedBy; }
    public void setLockedBy(String lockedBy) { this.lockedBy = lockedBy; }
    public Date getLockedAt() { return lockedAt; }
    public void setLockedAt(Date lockedAt) { this.lockedAt = lockedAt; }
    public String getLastError() { return lastError; }
    public void setLastError(String lastError) { this.lastError = lastError; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
    public Date getDeliveredTime() { return deliveredTime; }
    public void setDeliveredTime(Date deliveredTime) { this.deliveredTime = deliveredTime; }
}
