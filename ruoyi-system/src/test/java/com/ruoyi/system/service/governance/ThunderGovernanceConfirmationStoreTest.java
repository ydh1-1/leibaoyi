package com.ruoyi.system.service.governance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.test.util.ReflectionTestUtils;
import com.alibaba.fastjson2.JSON;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.domain.ThunderGovernancePlan;

/** 验证治理确认计划的短期存储、原子消费结果和操作人绑定。 */
class ThunderGovernanceConfirmationStoreTest
{
    private ThunderGovernanceConfirmationStore store;
    private StringRedisTemplate redisTemplate;
    private ValueOperations<String, String> valueOperations;

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setUp()
    {
        store = new ThunderGovernanceConfirmationStore();
        redisTemplate = org.mockito.Mockito.mock(StringRedisTemplate.class);
        valueOperations = org.mockito.Mockito.mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        ReflectionTestUtils.setField(store, "redisTemplate", redisTemplate);
        ReflectionTestUtils.setField(store, "confirmationTtlSeconds", 600L);
    }

    @Test
    void issuesRandomTokenWithConfiguredTtl()
    {
        when(valueOperations.setIfAbsent(any(), any(), any(Duration.class))).thenReturn(true);

        String token = store.issue(plan(9L));

        assertTrue(token.matches("^[0-9a-f-]{36}$"));
        verify(valueOperations).setIfAbsent(startsWith("thunder:governance:confirmation:"),
                any(), org.mockito.ArgumentMatchers.eq(Duration.ofSeconds(600)));
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    @Test
    void consumesPlanForSameOperator()
    {
        when(redisTemplate.execute(any(DefaultRedisScript.class), anyList()))
                .thenReturn(JSON.toJSONString(plan(9L)));

        assertEquals(9L, store.consume("token", 9L).getOperatorUserId());
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    @Test
    void rejectsPlanOwnedByDifferentOperator()
    {
        when(redisTemplate.execute(any(DefaultRedisScript.class), anyList()))
                .thenReturn(JSON.toJSONString(plan(9L)));

        assertThrows(ServiceException.class, () -> store.consume("token", 10L));
    }

    private static ThunderGovernancePlan plan(Long operatorId)
    {
        ThunderGovernancePlan plan = new ThunderGovernancePlan();
        plan.setOperatorUserId(operatorId);
        return plan;
    }
}
