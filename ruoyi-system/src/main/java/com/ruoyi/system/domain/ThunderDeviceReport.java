package com.ruoyi.system.domain;

import java.util.Date;

/**
 * 设备报文处理台账，用于幂等、顺序审计和问题追踪。
 * <p>同一设备的 messageId 只能出现一次；成功记录关联生成的观测主键和事件数量。</p>
 */
public class ThunderDeviceReport
{
    private Long reportId;
    private Long deviceId;
    private String messageId;
    private Long sourceSequence;
    private String requestHash;
    private String processStatus;
    private Long observationId;
    private Integer eventCount;
    private String failureReason;
    private Date receivedTime;
    private Date processedTime;

    public Long getReportId() { return reportId; }
    public void setReportId(Long reportId) { this.reportId = reportId; }
    public Long getDeviceId() { return deviceId; }
    public void setDeviceId(Long deviceId) { this.deviceId = deviceId; }
    public String getMessageId() { return messageId; }
    public void setMessageId(String messageId) { this.messageId = messageId; }
    public Long getSourceSequence() { return sourceSequence; }
    public void setSourceSequence(Long sourceSequence) { this.sourceSequence = sourceSequence; }
    public String getRequestHash() { return requestHash; }
    public void setRequestHash(String requestHash) { this.requestHash = requestHash; }
    public String getProcessStatus() { return processStatus; }
    public void setProcessStatus(String processStatus) { this.processStatus = processStatus; }
    public Long getObservationId() { return observationId; }
    public void setObservationId(Long observationId) { this.observationId = observationId; }
    public Integer getEventCount() { return eventCount; }
    public void setEventCount(Integer eventCount) { this.eventCount = eventCount; }
    public String getFailureReason() { return failureReason; }
    public void setFailureReason(String failureReason) { this.failureReason = failureReason; }
    public Date getReceivedTime() { return receivedTime; }
    public void setReceivedTime(Date receivedTime) { this.receivedTime = receivedTime; }
    public Date getProcessedTime() { return processedTime; }
    public void setProcessedTime(Date processedTime) { this.processedTime = processedTime; }
}
