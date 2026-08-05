package com.ruoyi.system.service.monitoring;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;

/** 雷暴核心链路的低基数业务指标入口。 */
@Component
public class ThunderMetrics
{
    private final MeterRegistry registry;
    private final Map<String, Counter> reportCounters = new ConcurrentHashMap<>();
    private final Map<String, Counter> outboxCounters = new ConcurrentHashMap<>();

    public ThunderMetrics(MeterRegistry registry)
    {
        this.registry = registry;
    }

    /** 记录设备报文最终 HTTP 处理结果；outcome 只能使用代码内固定枚举值。 */
    public void recordDeviceReport(String outcome)
    {
        reportCounters.computeIfAbsent(outcome, value -> Counter.builder("thunder.device.reports")
                .description("Thunder device report requests by final outcome")
                .tag("outcome", value).register(registry)).increment();
    }

    /** 记录 Outbox 状态转换结果；result 只能使用 delivered/retry/dead。 */
    public void recordOutboxDelivery(String result)
    {
        outboxCounters.computeIfAbsent(result, value -> Counter.builder("thunder.outbox.deliveries")
                .description("Thunder alert outbox delivery attempts by result")
                .tag("result", value).register(registry)).increment();
    }
}
