package com.ruoyi.system.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;

/** 雷暴告警及其状态。 */
public class ThunderAlert extends BaseEntity
{
    private static final long serialVersionUID = 1L;
    private Long alertId;
    private String alertCode;
    private Long stationId;
    private String stationName;
    private Long deviceId;
    private String deviceName;
    private Long ruleId;
    private Integer alarmLevel;
    private String levelName;
    private String levelColor;
    private String alarmType;
    private String alarmContent;
    /** 最近雷电距离km */
    private java.math.BigDecimal latestDistance;
    /** 最近雷电方位 */
    private String latestDirection;
    /** 处置状态（PENDING/IN_PROGRESS/COMPLETED） */
    private String disposeStatus;
    /** 处置内容（复选+补充） */
    private String disposeContent;
    /** 处置人 */
    private String disposeUserName;
    /** 处置时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date disposeTime;
    /** 解除方式（AUTO自动/MANUAL人工） */
    private String releaseType;
    /** 触发时使用的规则版本，保证历史告警可复算。 */
    private Integer ruleVersion;
    /** 触发时的完整规则 JSON，防止后续原地更新规则导致历史阈值丢失。 */
    private String ruleSnapshotJson;
    /** 触发判据与输入快照的 JSON。 */
    private String evidenceJson;
    /** 乐观锁版本，防止并发确认、更新和解除互相覆盖。 */
    private Integer lockVersion;
    private String alertStatus;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date firstEventTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date activeTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date lastEventTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date acknowledgeTime;
    private String acknowledgeUser;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date clearTime;
    private String handleRemark;
    private Long durationSeconds;
    private Long allClearRemainingSeconds;
    private String beginTime;
    private String endTime;

    public Long getAlertId() { return alertId; }
    public void setAlertId(Long alertId) { this.alertId = alertId; }
    public String getAlertCode() { return alertCode; }
    public void setAlertCode(String alertCode) { this.alertCode = alertCode; }
    public Long getStationId() { return stationId; }
    public void setStationId(Long stationId) { this.stationId = stationId; }
    public String getStationName() { return stationName; }
    public void setStationName(String stationName) { this.stationName = stationName; }
    public Long getDeviceId() { return deviceId; }
    public void setDeviceId(Long deviceId) { this.deviceId = deviceId; }
    public String getDeviceName() { return deviceName; }
    public void setDeviceName(String deviceName) { this.deviceName = deviceName; }
    public Long getRuleId() { return ruleId; }
    public void setRuleId(Long ruleId) { this.ruleId = ruleId; }
    public Integer getAlarmLevel() { return alarmLevel; }
    public void setAlarmLevel(Integer alarmLevel) { this.alarmLevel = alarmLevel; }
    public String getLevelName() { return levelName; }
    public void setLevelName(String levelName) { this.levelName = levelName; }
    public String getLevelColor() { return levelColor; }
    public void setLevelColor(String levelColor) { this.levelColor = levelColor; }
    public String getAlarmType() { return alarmType; }
    public void setAlarmType(String alarmType) { this.alarmType = alarmType; }
    public String getAlarmContent() { return alarmContent; }
    public void setAlarmContent(String alarmContent) { this.alarmContent = alarmContent; }
    public java.math.BigDecimal getLatestDistance() { return latestDistance; }
    public void setLatestDistance(java.math.BigDecimal latestDistance) { this.latestDistance = latestDistance; }
    public String getLatestDirection() { return latestDirection; }
    public void setLatestDirection(String latestDirection) { this.latestDirection = latestDirection; }
    public String getDisposeStatus() { return disposeStatus; }
    public void setDisposeStatus(String disposeStatus) { this.disposeStatus = disposeStatus; }
    public String getDisposeContent() { return disposeContent; }
    public void setDisposeContent(String disposeContent) { this.disposeContent = disposeContent; }
    public String getDisposeUserName() { return disposeUserName; }
    public void setDisposeUserName(String disposeUserName) { this.disposeUserName = disposeUserName; }
    public Date getDisposeTime() { return disposeTime; }
    public void setDisposeTime(Date disposeTime) { this.disposeTime = disposeTime; }
    public String getReleaseType() { return releaseType; }
    public void setReleaseType(String releaseType) { this.releaseType = releaseType; }
    public Integer getRuleVersion() { return ruleVersion; }
    public void setRuleVersion(Integer ruleVersion) { this.ruleVersion = ruleVersion; }
    public String getRuleSnapshotJson() { return ruleSnapshotJson; }
    public void setRuleSnapshotJson(String ruleSnapshotJson) { this.ruleSnapshotJson = ruleSnapshotJson; }
    public String getEvidenceJson() { return evidenceJson; }
    public void setEvidenceJson(String evidenceJson) { this.evidenceJson = evidenceJson; }
    public Integer getLockVersion() { return lockVersion; }
    public void setLockVersion(Integer lockVersion) { this.lockVersion = lockVersion; }
    public String getAlertStatus() { return alertStatus; }
    public void setAlertStatus(String alertStatus) { this.alertStatus = alertStatus; }
    public Date getFirstEventTime() { return firstEventTime; }
    public void setFirstEventTime(Date firstEventTime) { this.firstEventTime = firstEventTime; }
    public Date getActiveTime() { return activeTime; }
    public void setActiveTime(Date activeTime) { this.activeTime = activeTime; }
    public Date getLastEventTime() { return lastEventTime; }
    public void setLastEventTime(Date lastEventTime) { this.lastEventTime = lastEventTime; }
    public Date getAcknowledgeTime() { return acknowledgeTime; }
    public void setAcknowledgeTime(Date acknowledgeTime) { this.acknowledgeTime = acknowledgeTime; }
    public String getAcknowledgeUser() { return acknowledgeUser; }
    public void setAcknowledgeUser(String acknowledgeUser) { this.acknowledgeUser = acknowledgeUser; }
    public Date getClearTime() { return clearTime; }
    public void setClearTime(Date clearTime) { this.clearTime = clearTime; }
    public String getHandleRemark() { return handleRemark; }
    public void setHandleRemark(String handleRemark) { this.handleRemark = handleRemark; }
    public Long getDurationSeconds() { return durationSeconds; }
    public void setDurationSeconds(Long durationSeconds) { this.durationSeconds = durationSeconds; }
    public Long getAllClearRemainingSeconds() { return allClearRemainingSeconds; }
    public void setAllClearRemainingSeconds(Long allClearRemainingSeconds) { this.allClearRemainingSeconds = allClearRemainingSeconds; }
    public String getBeginTime() { return beginTime; }
    public void setBeginTime(String beginTime) { this.beginTime = beginTime; }
    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }
}
