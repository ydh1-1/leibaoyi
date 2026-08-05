package com.ruoyi.system.service.evaluation;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/** 纯规则引擎的输出，描述触发证据和是否满足解除前置条件。 */
public class ThunderAlertDecision
{
    private final boolean triggered;
    private final boolean clearCandidate;
    private final String alarmType;
    private final BigDecimal electricFieldRate;
    private final Map<String, Object> evidence;

    public ThunderAlertDecision(boolean triggered, boolean clearCandidate, String alarmType,
            BigDecimal electricFieldRate, Map<String, Object> evidence)
    {
        this.triggered = triggered;
        this.clearCandidate = clearCandidate;
        this.alarmType = alarmType;
        this.electricFieldRate = electricFieldRate;
        this.evidence = new LinkedHashMap<>(evidence);
    }

    public boolean isTriggered() { return triggered; }
    public boolean isClearCandidate() { return clearCandidate; }
    public String getAlarmType() { return alarmType; }
    public BigDecimal getElectricFieldRate() { return electricFieldRate; }
    public Map<String, Object> getEvidence() { return evidence; }
}
