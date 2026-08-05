package com.ruoyi.system.domain.dto;

import java.io.Serializable;

/** 设备报文处理回执；重复报文返回原处理结果而不重复写入业务数据。 */
public class ThunderDeviceReportResult implements Serializable
{
    private static final long serialVersionUID = 1L;
    private String messageId;
    private Long observationId;
    private Integer eventCount;
    private boolean duplicate;

    public String getMessageId() { return messageId; }
    public void setMessageId(String messageId) { this.messageId = messageId; }
    public Long getObservationId() { return observationId; }
    public void setObservationId(Long observationId) { this.observationId = observationId; }
    public Integer getEventCount() { return eventCount; }
    public void setEventCount(Integer eventCount) { this.eventCount = eventCount; }
    public boolean isDuplicate() { return duplicate; }
    public void setDuplicate(boolean duplicate) { this.duplicate = duplicate; }
}
