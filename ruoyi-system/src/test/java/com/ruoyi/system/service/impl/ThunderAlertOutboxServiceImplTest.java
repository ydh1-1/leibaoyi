package com.ruoyi.system.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import com.alibaba.fastjson2.JSON;
import com.ruoyi.system.domain.ThunderAlert;
import com.ruoyi.system.domain.ThunderAlertOutbox;
import com.ruoyi.system.mapper.ThunderAlertOutboxMapper;
import com.ruoyi.system.service.ThunderAlertChannel;
import com.ruoyi.system.service.monitoring.ThunderMetrics;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

/** 验证 Outbox 租约成功路径和失败转死信路径。 */
class ThunderAlertOutboxServiceImplTest
{
    private ThunderAlertOutboxServiceImpl service;
    private ThunderAlertOutboxMapper mapper;

    @BeforeEach
    void setUp()
    {
        mapper = org.mockito.Mockito.mock(ThunderAlertOutboxMapper.class);
        service = new ThunderAlertOutboxServiceImpl();
        ReflectionTestUtils.setField(service, "mapper", mapper);
        ReflectionTestUtils.setField(service, "metrics", new ThunderMetrics(new SimpleMeterRegistry()));
        ReflectionTestUtils.setField(service, "batchSize", 50);
        ReflectionTestUtils.setField(service, "maxAttempts", 3);
        ReflectionTestUtils.setField(service, "staleProcessingSeconds", 120);
    }

    @Test
    void marksSuccessfullyDeliveredLease()
    {
        ThunderAlertOutbox outbox = outbox(0);
        ReflectionTestUtils.setField(service, "channels", List.of(channel(false)));
        when(mapper.selectReady(50)).thenReturn(List.of(outbox));
        when(mapper.claim(eq(10L), any())).thenReturn(1);
        when(mapper.markDelivered(eq(10L), any())).thenReturn(1);

        assertEquals(1, service.dispatchReady());
        verify(mapper).markDelivered(eq(10L), any());
    }

    @Test
    void movesFinalFailureToDead()
    {
        ThunderAlertOutbox outbox = outbox(2);
        ReflectionTestUtils.setField(service, "channels", List.of(channel(true)));
        when(mapper.selectReady(50)).thenReturn(List.of(outbox));
        when(mapper.claim(eq(10L), any())).thenReturn(1);

        assertEquals(0, service.dispatchReady());
        verify(mapper).scheduleRetry(eq(10L), any(), any(), any(), eq("DEAD"));
    }

    private ThunderAlertOutbox outbox(int attempts)
    {
        ThunderAlert alert = new ThunderAlert();
        alert.setAlertId(20L);
        ThunderAlertOutbox outbox = new ThunderAlertOutbox();
        outbox.setOutboxId(10L);
        outbox.setAlertId(20L);
        outbox.setEventAction("NEW");
        outbox.setAttemptCount(attempts);
        outbox.setPayloadJson(JSON.toJSONString(alert));
        return outbox;
    }

    private ThunderAlertChannel channel(boolean fail)
    {
        return new ThunderAlertChannel()
        {
            @Override public String getChannelCode() { return "TEST"; }
            @Override public void deliver(ThunderAlertOutbox outbox, ThunderAlert alert)
            {
                if (fail) throw new IllegalStateException("test failure");
            }
        };
    }
}
