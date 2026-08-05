package com.ruoyi.system.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** 雷暴监测设备。 */
public class ThunderDevice extends BaseEntity
{
    private static final long serialVersionUID = 1L;
    private Long deviceId;
    @NotBlank @Size(max = 32) @Pattern(regexp = "[A-Za-z0-9._:-]+")
    private String deviceCode;
    @NotBlank @Size(max = 64)
    private String deviceName;
    @NotNull
    private Long stationId;
    private String stationName;
    @NotBlank @Pattern(regexp = "COMPOSITE|ELECTRIC_FIELD_MILL|LIGHTNING_DETECTOR")
    private String deviceType;
    @Size(max = 64)
    private String deviceModel;
    /** 设备角色（PRIMARY/STANDBY/AUXILIARY） */
    @Pattern(regexp = "PRIMARY|STANDBY|AUXILIARY")
    private String deviceRole;
    /** 通信协议 */
    @Size(max = 32)
    private String protocolType;
    /** 数据接收次数 */
    private Long receiveCount;
    /** 通信异常次数 */
    private Integer communicationErrorCount;
    @Size(max = 32)
    private String deviceIp;
    @Min(1) @Max(65535)
    private Integer devicePort;
    @Pattern(regexp = "0|1")
    private String onlineStatus;
    @Pattern(regexp = "NORMAL|FAULT|MAINTENANCE|COMMUNICATION_LOST")
    private String runningStatus;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date lastHeartbeatTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date lastDataTime;
    @Size(max = 64)
    private String softwareVersion;
    @Pattern(regexp = "0|1")
    private String status;

    public Long getDeviceId() { return deviceId; }
    public void setDeviceId(Long deviceId) { this.deviceId = deviceId; }
    public String getDeviceCode() { return deviceCode; }
    public void setDeviceCode(String deviceCode) { this.deviceCode = deviceCode; }
    public String getDeviceName() { return deviceName; }
    public void setDeviceName(String deviceName) { this.deviceName = deviceName; }
    public Long getStationId() { return stationId; }
    public void setStationId(Long stationId) { this.stationId = stationId; }
    public String getStationName() { return stationName; }
    public void setStationName(String stationName) { this.stationName = stationName; }
    public String getDeviceType() { return deviceType; }
    public void setDeviceType(String deviceType) { this.deviceType = deviceType; }
    public String getDeviceModel() { return deviceModel; }
    public void setDeviceModel(String deviceModel) { this.deviceModel = deviceModel; }
    public String getDeviceRole() { return deviceRole; }
    public void setDeviceRole(String deviceRole) { this.deviceRole = deviceRole; }
    public String getProtocolType() { return protocolType; }
    public void setProtocolType(String protocolType) { this.protocolType = protocolType; }
    public Long getReceiveCount() { return receiveCount; }
    public void setReceiveCount(Long receiveCount) { this.receiveCount = receiveCount; }
    public Integer getCommunicationErrorCount() { return communicationErrorCount; }
    public void setCommunicationErrorCount(Integer communicationErrorCount) { this.communicationErrorCount = communicationErrorCount; }
    public String getDeviceIp() { return deviceIp; }
    public void setDeviceIp(String deviceIp) { this.deviceIp = deviceIp; }
    public Integer getDevicePort() { return devicePort; }
    public void setDevicePort(Integer devicePort) { this.devicePort = devicePort; }
    public String getOnlineStatus() { return onlineStatus; }
    public void setOnlineStatus(String onlineStatus) { this.onlineStatus = onlineStatus; }
    public String getRunningStatus() { return runningStatus; }
    public void setRunningStatus(String runningStatus) { this.runningStatus = runningStatus; }
    public Date getLastHeartbeatTime() { return lastHeartbeatTime; }
    public void setLastHeartbeatTime(Date lastHeartbeatTime) { this.lastHeartbeatTime = lastHeartbeatTime; }
    public Date getLastDataTime() { return lastDataTime; }
    public void setLastDataTime(Date lastDataTime) { this.lastDataTime = lastDataTime; }
    public String getSoftwareVersion() { return softwareVersion; }
    public void setSoftwareVersion(String softwareVersion) { this.softwareVersion = softwareVersion; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
