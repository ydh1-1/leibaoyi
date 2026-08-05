package com.ruoyi.system.domain;

import java.math.BigDecimal;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;

/** 雷电定位事件，可来自模拟器或经过认证的真实设备。 */
public class ThunderLightningEvent extends BaseEntity
{
    private static final long serialVersionUID = 1L;
    private Long eventId;
    private String eventCode;
    private String sourceEventId;
    private String sourceMessageId;
    private Long stationId;
    private String stationName;
    private Long deviceId;
    private String deviceName;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date eventTime;
    private BigDecimal distanceKm;
    private String distanceRange;
    private BigDecimal direction;
    private String lightningType;
    private String polarity;
    private BigDecimal amplitude;
    private BigDecimal strikeLatitude;
    private BigDecimal strikeLongitude;
    private String qualityLevel;
    private Long eventAgeSeconds;
    private String beginTime;
    private String endTime;

    public Long getEventId() { return eventId; }
    public void setEventId(Long eventId) { this.eventId = eventId; }
    public String getEventCode() { return eventCode; }
    public void setEventCode(String eventCode) { this.eventCode = eventCode; }
    public String getSourceEventId() { return sourceEventId; }
    public void setSourceEventId(String sourceEventId) { this.sourceEventId = sourceEventId; }
    public String getSourceMessageId() { return sourceMessageId; }
    public void setSourceMessageId(String sourceMessageId) { this.sourceMessageId = sourceMessageId; }
    public Long getStationId() { return stationId; }
    public void setStationId(Long stationId) { this.stationId = stationId; }
    public String getStationName() { return stationName; }
    public void setStationName(String stationName) { this.stationName = stationName; }
    public Long getDeviceId() { return deviceId; }
    public void setDeviceId(Long deviceId) { this.deviceId = deviceId; }
    public String getDeviceName() { return deviceName; }
    public void setDeviceName(String deviceName) { this.deviceName = deviceName; }
    public Date getEventTime() { return eventTime; }
    public void setEventTime(Date eventTime) { this.eventTime = eventTime; }
    public BigDecimal getDistanceKm() { return distanceKm; }
    public void setDistanceKm(BigDecimal distanceKm) { this.distanceKm = distanceKm; }
    public String getDistanceRange() { return distanceRange; }
    public void setDistanceRange(String distanceRange) { this.distanceRange = distanceRange; }
    public BigDecimal getDirection() { return direction; }
    public void setDirection(BigDecimal direction) { this.direction = direction; }
    public String getLightningType() { return lightningType; }
    public void setLightningType(String lightningType) { this.lightningType = lightningType; }
    public String getPolarity() { return polarity; }
    public void setPolarity(String polarity) { this.polarity = polarity; }
    public BigDecimal getAmplitude() { return amplitude; }
    public void setAmplitude(BigDecimal amplitude) { this.amplitude = amplitude; }
    public BigDecimal getStrikeLatitude() { return strikeLatitude; }
    public void setStrikeLatitude(BigDecimal strikeLatitude) { this.strikeLatitude = strikeLatitude; }
    public BigDecimal getStrikeLongitude() { return strikeLongitude; }
    public void setStrikeLongitude(BigDecimal strikeLongitude) { this.strikeLongitude = strikeLongitude; }
    public String getQualityLevel() { return qualityLevel; }
    public void setQualityLevel(String qualityLevel) { this.qualityLevel = qualityLevel; }
    public Long getEventAgeSeconds() { return eventAgeSeconds; }
    public void setEventAgeSeconds(Long eventAgeSeconds) { this.eventAgeSeconds = eventAgeSeconds; }
    public String getBeginTime() { return beginTime; }
    public void setBeginTime(String beginTime) { this.beginTime = beginTime; }
    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }
}
