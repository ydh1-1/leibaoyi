package com.ruoyi.system.service.impl;

import java.net.InetAddress;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import com.alibaba.fastjson2.JSON;
import com.ruoyi.system.domain.ThunderAlert;
import com.ruoyi.system.domain.ThunderAlertOutbox;
import com.ruoyi.system.event.ThunderAlertEvent;
import com.ruoyi.system.mapper.ThunderAlertOutboxMapper;
import com.ruoyi.system.service.IThunderAlertOutboxService;
import com.ruoyi.system.service.ThunderAlertChannel;
import com.ruoyi.system.service.monitoring.ThunderMetrics;

/**
 * 数据库 Outbox 投递器。
 * <p>多实例通过条件更新领取记录；失败按指数退避重试，超过上限进入 DEAD 供人工处理。</p>
 */
@Service
public class ThunderAlertOutboxServiceImpl implements IThunderAlertOutboxService
{
    private static final Logger log = LoggerFactory.getLogger(ThunderAlertOutboxServiceImpl.class);

    @Autowired private ThunderAlertOutboxMapper mapper;
    @Autowired private ThunderMetrics metrics;
    @Autowired(required = false) private List<ThunderAlertChannel> channels;
    @Value("${thunder.outbox.batch-size:50}") private int batchSize;
    @Value("${thunder.outbox.max-attempts:10}") private int maxAttempts;
    @Value("${thunder.outbox.stale-processing-seconds:120}") private int staleProcessingSeconds;
    private final String workerId = buildWorkerId();

    @Override
    public void enqueue(ThunderAlertEvent.Action action, ThunderAlert alert)
    {
        // 持续 UPDATE 由监控快照承载，Outbox 只记录具有业务语义的状态转换。
        if (action == null || alert == null || action == ThunderAlertEvent.Action.UPDATE) return;
        ThunderAlertOutbox outbox = new ThunderAlertOutbox();
        outbox.setAlertId(alert.getAlertId());
        outbox.setEventAction(action.name());
        outbox.setPayloadJson(JSON.toJSONString(alert, "yyyy-MM-dd HH:mm:ss.SSS"));
        mapper.insert(outbox);
    }

    /** 定时执行由 Spring 调用；无入参，返回本轮成功投递数供管理接口和测试使用。 */
    @Scheduled(fixedDelayString = "${thunder.outbox.dispatch-interval-millis:1000}")
    @Override
    public int dispatchReady()
    {
        mapper.recoverStale(staleProcessingSeconds, maxAttempts);
        int delivered = 0;
        for (ThunderAlertOutbox outbox : mapper.selectReady(Math.max(1, Math.min(batchSize, 500))))
        {
            if (mapper.claim(outbox.getOutboxId(), workerId) == 0) continue;
            try
            {
                if (channels == null || channels.isEmpty())
                {
                    throw new IllegalStateException("没有可用的雷暴告警通知通道");
                }
                ThunderAlert alert = JSON.parseObject(outbox.getPayloadJson(), ThunderAlert.class);
                for (ThunderAlertChannel channel : channels)
                {
                    channel.deliver(outbox, alert);
                }
                if (mapper.markDelivered(outbox.getOutboxId(), workerId) > 0)
                {
                    metrics.recordOutboxDelivery("delivered");
                    delivered++;
                }
                else
                {
                    log.error("Outbox 投递完成但租约已经失效 outboxId={} workerId={}",
                            outbox.getOutboxId(), workerId);
                }
            }
            catch (Exception exception)
            {
                int attempts = outbox.getAttemptCount() == null ? 1 : outbox.getAttemptCount() + 1;
                boolean dead = attempts >= maxAttempts;
                long delaySeconds = Math.min(300L, 1L << Math.min(attempts, 8));
                String message = abbreviate(exception.getMessage(), 1000);
                mapper.scheduleRetry(outbox.getOutboxId(), workerId,
                        new Date(System.currentTimeMillis() + delaySeconds * 1000L), message,
                        dead ? "DEAD" : "RETRY");
                metrics.recordOutboxDelivery(dead ? "dead" : "retry");
                log.error("雷暴告警 Outbox 投递失败 outboxId={} attempts={} dead={}",
                        outbox.getOutboxId(), attempts, dead, exception);
            }
        }
        return delivered;
    }

    /** 查询运维可见的 Outbox 记录；分页由控制器的 PageHelper 上下文提供。 */
    @Override
    public List<ThunderAlertOutbox> selectList(ThunderAlertOutbox filter)
    {
        return mapper.selectList(filter);
    }

    /** 只允许将 DEAD 记录重置为 RETRY，其他状态不会被覆盖。 */
    @Override
    public int retryDead(Long outboxId)
    {
        return mapper.retryDead(outboxId);
    }

    private static String buildWorkerId()
    {
        try
        {
            return InetAddress.getLocalHost().getHostName() + "-" + UUID.randomUUID();
        }
        catch (Exception exception)
        {
            return "worker-" + UUID.randomUUID();
        }
    }

    private static String abbreviate(String value, int max)
    {
        if (value == null || value.isBlank()) return "未知投递错误";
        return value.length() <= max ? value : value.substring(0, max);
    }
}
