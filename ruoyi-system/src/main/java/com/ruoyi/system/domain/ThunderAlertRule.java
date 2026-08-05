package com.ruoyi.system.domain;

import java.math.BigDecimal;
import com.ruoyi.common.core.domain.BaseEntity;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** 可配置的雷暴告警规则。 */
public class ThunderAlertRule extends BaseEntity
{
    private static final long serialVersionUID = 1L;
    private Long ruleId;
    @NotBlank @Size(max = 64)
    private String ruleName;
    @NotNull @Min(1) @Max(4)
    private Integer alarmLevel;
    @DecimalMin("0.01") @DecimalMax("1000")
    private BigDecimal innerDistance;
    @DecimalMin("0.01") @DecimalMax("1000")
    private BigDecimal outerDistance;
    @Min(1) @Max(100000)
    private Integer strikeCountThreshold;
    @NotNull @Min(1) @Max(86400)
    private Integer statisticsWindowSeconds;
    @DecimalMin("0.01") @DecimalMax("1000000")
    private BigDecimal electricFieldThreshold;
    /** 电场变化率阈值（V/m每秒），用于电场微分判定，滤除缓变干扰 */
    @DecimalMin("0.01") @DecimalMax("1000000")
    private BigDecimal electricFieldRateThreshold;
    /** 解除电场阈值相对触发阈值的比例，用于形成迟滞区间。 */
    @DecimalMin("0.10") @DecimalMax("0.99")
    private BigDecimal fieldClearRatio;
    /** 新告警需要连续满足触发条件的样本数。 */
    @Min(1) @Max(100)
    private Integer triggerConsecutiveSamples;
    /** 自动解除需要连续满足安全条件的样本数。 */
    @Min(1) @Max(100)
    private Integer clearConsecutiveSamples;
    /** 规则版本，告警证据保存该版本以支持历史复算。 */
    private Integer ruleVersion;
    @Min(1) @Max(1440)
    private Integer allClearMinutes;
    @Pattern(regexp = "0|1")
    private String includeCloudLightning;
    @Pattern(regexp = "0|1")
    private String enabled;
    @NotBlank @Size(max = 32)
    private String levelName;
    @Pattern(regexp = "#[0-9A-Fa-f]{6}")
    private String levelColor;
    @Min(0) @Max(9999)
    private Integer sortOrder;

    public Long getRuleId() { return ruleId; }
    public void setRuleId(Long ruleId) { this.ruleId = ruleId; }
    public String getRuleName() { return ruleName; }
    public void setRuleName(String ruleName) { this.ruleName = ruleName; }
    public Integer getAlarmLevel() { return alarmLevel; }
    public void setAlarmLevel(Integer alarmLevel) { this.alarmLevel = alarmLevel; }
    public BigDecimal getInnerDistance() { return innerDistance; }
    public void setInnerDistance(BigDecimal innerDistance) { this.innerDistance = innerDistance; }
    public BigDecimal getOuterDistance() { return outerDistance; }
    public void setOuterDistance(BigDecimal outerDistance) { this.outerDistance = outerDistance; }
    public Integer getStrikeCountThreshold() { return strikeCountThreshold; }
    public void setStrikeCountThreshold(Integer strikeCountThreshold) { this.strikeCountThreshold = strikeCountThreshold; }
    public Integer getStatisticsWindowSeconds() { return statisticsWindowSeconds; }
    public void setStatisticsWindowSeconds(Integer statisticsWindowSeconds) { this.statisticsWindowSeconds = statisticsWindowSeconds; }
    public BigDecimal getElectricFieldThreshold() { return electricFieldThreshold; }
    public void setElectricFieldThreshold(BigDecimal electricFieldThreshold) { this.electricFieldThreshold = electricFieldThreshold; }
    public BigDecimal getElectricFieldRateThreshold() { return electricFieldRateThreshold; }
    public void setElectricFieldRateThreshold(BigDecimal electricFieldRateThreshold) { this.electricFieldRateThreshold = electricFieldRateThreshold; }
    public BigDecimal getFieldClearRatio() { return fieldClearRatio; }
    public void setFieldClearRatio(BigDecimal fieldClearRatio) { this.fieldClearRatio = fieldClearRatio; }
    public Integer getTriggerConsecutiveSamples() { return triggerConsecutiveSamples; }
    public void setTriggerConsecutiveSamples(Integer triggerConsecutiveSamples) { this.triggerConsecutiveSamples = triggerConsecutiveSamples; }
    public Integer getClearConsecutiveSamples() { return clearConsecutiveSamples; }
    public void setClearConsecutiveSamples(Integer clearConsecutiveSamples) { this.clearConsecutiveSamples = clearConsecutiveSamples; }
    public Integer getRuleVersion() { return ruleVersion; }
    public void setRuleVersion(Integer ruleVersion) { this.ruleVersion = ruleVersion; }
    public Integer getAllClearMinutes() { return allClearMinutes; }
    public void setAllClearMinutes(Integer allClearMinutes) { this.allClearMinutes = allClearMinutes; }
    public String getIncludeCloudLightning() { return includeCloudLightning; }
    public void setIncludeCloudLightning(String includeCloudLightning) { this.includeCloudLightning = includeCloudLightning; }
    public String getEnabled() { return enabled; }
    public void setEnabled(String enabled) { this.enabled = enabled; }
    public String getLevelName() { return levelName; }
    public void setLevelName(String levelName) { this.levelName = levelName; }
    public String getLevelColor() { return levelColor; }
    public void setLevelColor(String levelColor) { this.levelColor = levelColor; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
}
