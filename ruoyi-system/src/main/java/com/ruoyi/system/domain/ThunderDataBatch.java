package com.ruoyi.system.domain;

import java.util.Collections;
import java.util.List;

/**
 * 一次数据拉取得到的原始批次。
 * <p>拉取型数据源（模拟器、MQTT、Modbus）通过 {@link ThunderDataSource#pull()}
 * 返回该批次；HTTP 推送入口在完成鉴权与幂等校验后构造同类批次，二者最终都由
 * {@code ThunderDataIngestService} 统一落库并判定告警。</p>
 */
public class ThunderDataBatch
{
    private final List<ThunderObservation> observations;
    private final List<ThunderLightningEvent> events;

    public ThunderDataBatch(List<ThunderObservation> observations, List<ThunderLightningEvent> events)
    {
        this.observations = observations == null ? Collections.emptyList() : observations;
        this.events = events == null ? Collections.emptyList() : events;
    }

    public static ThunderDataBatch empty()
    {
        return new ThunderDataBatch(Collections.emptyList(), Collections.emptyList());
    }

    public List<ThunderObservation> getObservations() { return observations; }
    public List<ThunderLightningEvent> getEvents() { return events; }
    public boolean isEmpty()
    {
        return observations.isEmpty() && events.isEmpty();
    }
}
