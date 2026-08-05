package com.ruoyi.system.service.governance;

import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;
import com.alibaba.fastjson2.JSON;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.domain.ThunderGovernancePlan;

/**
 * 在 Redis 中保存并原子消费数据治理确认计划。
 * 一次性令牌绑定预览计划和操作人，避免重复提交或篡改删除边界。
 */
@Component
public class ThunderGovernanceConfirmationStore
{
    private static final String KEY_PREFIX = "thunder:governance:confirmation:";
    private static final DefaultRedisScript<String> CONSUME_SCRIPT = new DefaultRedisScript<>(
            "local v=redis.call('get',KEYS[1]); if v then redis.call('del',KEYS[1]); end; return v;",
            String.class);

    @Autowired private StringRedisTemplate redisTemplate;

    @Value("${thunder.governance.confirmation-ttl-seconds:600}")
    private long confirmationTtlSeconds;

    /** 保存预览计划并返回不可预测的一次性令牌。 */
    public String issue(ThunderGovernancePlan plan)
    {
        String token = UUID.randomUUID().toString();
        Boolean stored = redisTemplate.opsForValue().setIfAbsent(KEY_PREFIX + token,
                JSON.toJSONString(plan), Duration.ofSeconds(confirmationTtlSeconds));
        if (!Boolean.TRUE.equals(stored))
        {
            throw new ServiceException("无法签发数据治理确认令牌，请稍后重试");
        }
        return token;
    }

    /** 原子读取并删除令牌；任何校验失败都要求重新预览。 */
    public ThunderGovernancePlan consume(String token, Long operatorUserId)
    {
        String payload = redisTemplate.execute(CONSUME_SCRIPT, List.of(KEY_PREFIX + token));
        if (payload == null || payload.isBlank())
        {
            throw new ServiceException("数据治理确认令牌无效、已使用或已过期");
        }
        ThunderGovernancePlan plan;
        try
        {
            plan = JSON.parseObject(payload, ThunderGovernancePlan.class);
        }
        catch (Exception exception)
        {
            throw new ServiceException("数据治理确认计划损坏，请重新预览");
        }
        if (plan.getOperatorUserId() == null || !plan.getOperatorUserId().equals(operatorUserId))
        {
            throw new ServiceException("数据治理确认令牌不属于当前操作人");
        }
        return plan;
    }

    public long getConfirmationTtlSeconds()
    {
        return confirmationTtlSeconds;
    }
}
