package com.ruoyi.system.domain;

import java.util.Date;

/**
 * 数据治理运行审计记录，持续保存每个已提交批次的累计删除量。
 * 即使后续批次失败，也能据此判断已发生的不可逆影响。
 */
public class ThunderGovernanceRun
{
    private Long runId;
    private String runCode;
    private String triggerType;
    private Long requestedBy;
    private String observationBefore;
    private String eventBefore;
    private String alertBefore;
    private long observationPreviewCount;
    private long eventPreviewCount;
    private long alertPreviewCount;
    private long observationDeletedCount;
    private long eventDeletedCount;
    private long alertDeletedCount;
    private String runStatus;
    private String errorMessage;
    private Date startTime;
    private Date finishTime;

    public Long getRunId() { return runId; }
    public void setRunId(Long runId) { this.runId = runId; }
    public String getRunCode() { return runCode; }
    public void setRunCode(String runCode) { this.runCode = runCode; }
    public String getTriggerType() { return triggerType; }
    public void setTriggerType(String triggerType) { this.triggerType = triggerType; }
    public Long getRequestedBy() { return requestedBy; }
    public void setRequestedBy(Long requestedBy) { this.requestedBy = requestedBy; }
    public String getObservationBefore() { return observationBefore; }
    public void setObservationBefore(String observationBefore) { this.observationBefore = observationBefore; }
    public String getEventBefore() { return eventBefore; }
    public void setEventBefore(String eventBefore) { this.eventBefore = eventBefore; }
    public String getAlertBefore() { return alertBefore; }
    public void setAlertBefore(String alertBefore) { this.alertBefore = alertBefore; }
    public long getObservationPreviewCount() { return observationPreviewCount; }
    public void setObservationPreviewCount(long value) { this.observationPreviewCount = value; }
    public long getEventPreviewCount() { return eventPreviewCount; }
    public void setEventPreviewCount(long value) { this.eventPreviewCount = value; }
    public long getAlertPreviewCount() { return alertPreviewCount; }
    public void setAlertPreviewCount(long value) { this.alertPreviewCount = value; }
    public long getObservationDeletedCount() { return observationDeletedCount; }
    public void setObservationDeletedCount(long value) { this.observationDeletedCount = value; }
    public long getEventDeletedCount() { return eventDeletedCount; }
    public void setEventDeletedCount(long value) { this.eventDeletedCount = value; }
    public long getAlertDeletedCount() { return alertDeletedCount; }
    public void setAlertDeletedCount(long value) { this.alertDeletedCount = value; }
    public String getRunStatus() { return runStatus; }
    public void setRunStatus(String runStatus) { this.runStatus = runStatus; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
    public Date getStartTime() { return startTime; }
    public void setStartTime(Date startTime) { this.startTime = startTime; }
    public Date getFinishTime() { return finishTime; }
    public void setFinishTime(Date finishTime) { this.finishTime = finishTime; }
}
