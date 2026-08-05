package com.ruoyi.system.domain.dto;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 真实雷暴设备的强类型上报协议。
 * <p>设备使用请求头完成身份认证和防重放，本对象只承载经过签名保护的业务载荷。
 * messageId 与 sequence 用于实现端到端幂等和设备报文顺序审计。</p>
 */
public class ThunderDeviceReportRequest implements Serializable
{
    private static final long serialVersionUID = 1L;

    @NotBlank @Size(max = 32) @Pattern(regexp = "[A-Za-z0-9._:-]+")
    private String deviceCode;
    @NotBlank @Size(max = 64) @Pattern(regexp = "[A-Za-z0-9._:-]+")
    private String messageId;
    @NotNull @Min(0)
    private Long sequence;
    @NotNull @Valid
    private Observation observation;
    @Valid @Size(max = 200)
    private List<Event> events = new ArrayList<>();

    public String getDeviceCode() { return deviceCode; }
    public void setDeviceCode(String deviceCode) { this.deviceCode = deviceCode; }
    public String getMessageId() { return messageId; }
    public void setMessageId(String messageId) { this.messageId = messageId; }
    public Long getSequence() { return sequence; }
    public void setSequence(Long sequence) { this.sequence = sequence; }
    public Observation getObservation() { return observation; }
    public void setObservation(Observation observation) { this.observation = observation; }
    public List<Event> getEvents() { return events == null ? List.of() : events; }
    public void setEvents(List<Event> events) { this.events = events; }

    /** 单次连续观测，时间统一使用 UTC Unix 毫秒，避免设备时区解释不一致。 */
    public static class Observation implements Serializable
    {
        private static final long serialVersionUID = 1L;
        @NotNull
        private Long collectTime;
        @DecimalMin("-1000000") @DecimalMax("1000000")
        private BigDecimal electricField;
        @Min(0) @Max(100000)
        private Integer strikeCount1min;
        @DecimalMin("0") @DecimalMax("1000")
        private BigDecimal nearestDistance;
        @Pattern(regexp = "A|B|C|UNKNOWN")
        private String qualityLevel = "UNKNOWN";

        public Long getCollectTime() { return collectTime; }
        public void setCollectTime(Long collectTime) { this.collectTime = collectTime; }
        public BigDecimal getElectricField() { return electricField; }
        public void setElectricField(BigDecimal electricField) { this.electricField = electricField; }
        public Integer getStrikeCount1min() { return strikeCount1min; }
        public void setStrikeCount1min(Integer strikeCount1min) { this.strikeCount1min = strikeCount1min; }
        public BigDecimal getNearestDistance() { return nearestDistance; }
        public void setNearestDistance(BigDecimal nearestDistance) { this.nearestDistance = nearestDistance; }
        public String getQualityLevel() { return qualityLevel; }
        public void setQualityLevel(String qualityLevel) { this.qualityLevel = qualityLevel; }
    }

    /** 单次雷电定位事件；sourceEventId 由设备生成并在设备生命周期内保持唯一。 */
    public static class Event implements Serializable
    {
        private static final long serialVersionUID = 1L;
        @NotBlank @Size(max = 64)
        private String sourceEventId;
        @NotNull
        private Long eventTime;
        @DecimalMin("0") @DecimalMax("1000")
        private BigDecimal distanceKm;
        @DecimalMin("0") @DecimalMax("360")
        private BigDecimal direction;
        @Pattern(regexp = "CLOUD_TO_GROUND|INTRA_CLOUD|CLOUD_TO_CLOUD|UNKNOWN")
        private String lightningType = "UNKNOWN";
        @Pattern(regexp = "POSITIVE|NEGATIVE|UNKNOWN")
        private String polarity = "UNKNOWN";
        @DecimalMin("-1000") @DecimalMax("1000")
        private BigDecimal amplitude;
        @NotNull @DecimalMin("-90") @DecimalMax("90")
        private BigDecimal strikeLatitude;
        @NotNull @DecimalMin("-180") @DecimalMax("180")
        private BigDecimal strikeLongitude;
        @Pattern(regexp = "A|B|C|UNKNOWN")
        private String qualityLevel = "UNKNOWN";

        public String getSourceEventId() { return sourceEventId; }
        public void setSourceEventId(String sourceEventId) { this.sourceEventId = sourceEventId; }
        public Long getEventTime() { return eventTime; }
        public void setEventTime(Long eventTime) { this.eventTime = eventTime; }
        public BigDecimal getDistanceKm() { return distanceKm; }
        public void setDistanceKm(BigDecimal distanceKm) { this.distanceKm = distanceKm; }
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
    }
}
