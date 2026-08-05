package com.ruoyi.system.service.evaluation;

import java.util.Date;
import com.ruoyi.system.domain.ThunderObservation;

/**
 * 告警规则一次确定性计算所需的完整上下文。
 * <p>该对象不持有 Mapper 或 Spring 组件，便于历史数据回放和纯单元测试。</p>
 */
public class ThunderEvaluationContext
{
    private final ThunderObservation current;
    private final ThunderObservation previous;
    private final int recentStrikeCount;
    private final Date lastLightningTime;
    private final boolean alertOpen;

    public ThunderEvaluationContext(ThunderObservation current, ThunderObservation previous,
            int recentStrikeCount, Date lastLightningTime, boolean alertOpen)
    {
        this.current = current;
        this.previous = previous;
        this.recentStrikeCount = recentStrikeCount;
        this.lastLightningTime = lastLightningTime;
        this.alertOpen = alertOpen;
    }

    public ThunderObservation getCurrent() { return current; }
    public ThunderObservation getPrevious() { return previous; }
    public int getRecentStrikeCount() { return recentStrikeCount; }
    public Date getLastLightningTime() { return lastLightningTime; }
    public boolean isAlertOpen() { return alertOpen; }
}
