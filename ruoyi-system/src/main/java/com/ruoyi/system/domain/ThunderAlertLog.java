package com.ruoyi.system.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 雷暴告警状态变化日志。
 * <p>action 枚举固定：NEW/ESCALATE/ACKNOWLEDGE/DISPOSE/CLEAR/RELEASE；CLEAR=自动解除，RELEASE=人工解除。</p>
 */
public class ThunderAlertLog extends BaseEntity
{
    private static final long serialVersionUID = 1L;
    private Long logId;
    private Long alertId;
    private Long deviceId;
    private String action;
    private Integer fromLevel;
    private Integer toLevel;
    private Integer alarmLevel;
    private String content;
    private String operator;

    public Long getLogId() { return logId; }
    public void setLogId(Long logId) { this.logId = logId; }
    public Long getAlertId() { return alertId; }
    public void setAlertId(Long alertId) { this.alertId = alertId; }
    public Long getDeviceId() { return deviceId; }
    public void setDeviceId(Long deviceId) { this.deviceId = deviceId; }
    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
    public Integer getFromLevel() { return fromLevel; }
    public void setFromLevel(Integer fromLevel) { this.fromLevel = fromLevel; }
    public Integer getToLevel() { return toLevel; }
    public void setToLevel(Integer toLevel) { this.toLevel = toLevel; }
    public Integer getAlarmLevel() { return alarmLevel; }
    public void setAlarmLevel(Integer alarmLevel) { this.alarmLevel = alarmLevel; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getOperator() { return operator; }
    public void setOperator(String operator) { this.operator = operator; }
}
