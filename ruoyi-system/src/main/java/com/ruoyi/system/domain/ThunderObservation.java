package com.ruoyi.system.domain;

import java.math.BigDecimal;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 雷暴连续观测数据。
 * <p>sourceMessageId 和 qualityLevel 用于把规范化样本追溯到原始设备报文，
 * 并阻止低质量样本直接影响安全告警。</p>
 */
public class ThunderObservation extends BaseEntity
{
    private static final long serialVersionUID = 1L;
    private Long observationId;
    private Long stationId;
    private Long deviceId;
    private BigDecimal electricField;
    /** 电场变化率（内部单位 V/m每秒） */
    private BigDecimal fieldChangeRate;
    private Integer strikeCount1min;
    private BigDecimal nearestDistance;
    /** 最近雷电方位（西北/东南等） */
    private String nearestDirection;
    private Integer thunderLevel;
    private String simulationState;
    private String sourceMessageId;
    private String qualityLevel;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date collectTime;

    public Long getObservationId() { return observationId; }
    public void setObservationId(Long observationId) { this.observationId = observationId; }
    public Long getStationId() { return stationId; }
    public void setStationId(Long stationId) { this.stationId = stationId; }
    public Long getDeviceId() { return deviceId; }
    public void setDeviceId(Long deviceId) { this.deviceId = deviceId; }
    public BigDecimal getElectricField() { return electricField; }
    public void setElectricField(BigDecimal electricField) { this.electricField = electricField; }
    public BigDecimal getFieldChangeRate() { return fieldChangeRate; }
    public void setFieldChangeRate(BigDecimal fieldChangeRate) { this.fieldChangeRate = fieldChangeRate; }
    public Integer getStrikeCount1min() { return strikeCount1min; }
    public void setStrikeCount1min(Integer strikeCount1min) { this.strikeCount1min = strikeCount1min; }
    public BigDecimal getNearestDistance() { return nearestDistance; }
    public void setNearestDistance(BigDecimal nearestDistance) { this.nearestDistance = nearestDistance; }
    public String getNearestDirection() { return nearestDirection; }
    public void setNearestDirection(String nearestDirection) { this.nearestDirection = nearestDirection; }
    public Integer getThunderLevel() { return thunderLevel; }
    public void setThunderLevel(Integer thunderLevel) { this.thunderLevel = thunderLevel; }
    public String getSimulationState() { return simulationState; }
    public void setSimulationState(String simulationState) { this.simulationState = simulationState; }
    public String getSourceMessageId() { return sourceMessageId; }
    public void setSourceMessageId(String sourceMessageId) { this.sourceMessageId = sourceMessageId; }
    public String getQualityLevel() { return qualityLevel; }
    public void setQualityLevel(String qualityLevel) { this.qualityLevel = qualityLevel; }
    public Date getCollectTime() { return collectTime; }
    public void setCollectTime(Date collectTime) { this.collectTime = collectTime; }
}
