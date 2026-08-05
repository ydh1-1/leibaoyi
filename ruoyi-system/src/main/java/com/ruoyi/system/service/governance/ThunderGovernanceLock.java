package com.ruoyi.system.service.governance;

import java.time.Duration;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;
import com.ruoyi.common.exception.ServiceException;

/**
 * 数据治理跨实例互斥锁。锁值是本次运行的唯一所有者标识，续期和释放均使用比较后操作的 Lua 脚本。
 */
@Component
public class ThunderGovernanceLock
{
    private static final Logger log = LoggerFactory.getLogger(ThunderGovernanceLock.class);
    private static final String LOCK_KEY = "thunder:governance:execution-lock";
    private static final DefaultRedisScript<Long> RENEW_SCRIPT = new DefaultRedisScript<>(
            "if redis.call('get',KEYS[1])==ARGV[1] then return redis.call('expire',KEYS[1],ARGV[2]) else return 0 end",
            Long.class);
    private static final DefaultRedisScript<Long> RELEASE_SCRIPT = new DefaultRedisScript<>(
            "if redis.call('get',KEYS[1])==ARGV[1] then return redis.call('del',KEYS[1]) else return 0 end",
            Long.class);

    @Autowired private StringRedisTemplate redisTemplate;

    @Value("${thunder.governance.lock-ttl-seconds:1800}")
    private long lockTtlSeconds;

    /** 尝试获得治理锁；false 表示已有其他实例运行。 */
    public boolean acquire(String owner)
    {
        Boolean acquired = redisTemplate.opsForValue().setIfAbsent(
                LOCK_KEY, owner, Duration.ofSeconds(lockTtlSeconds));
        return Boolean.TRUE.equals(acquired);
    }

    /** 每个批次前确认所有权并续期；失去锁时立即中止后续删除。 */
    public void renew(String owner)
    {
        Long renewed = redisTemplate.execute(RENEW_SCRIPT, List.of(LOCK_KEY), owner,
                String.valueOf(lockTtlSeconds));
        if (!Long.valueOf(1L).equals(renewed))
        {
            throw new ServiceException("数据治理分布式锁已丢失，已停止后续批次");
        }
    }

    /** 比较所有者后尽力释放，不让 Redis 释放异常覆盖原始治理结果。 */
    public void release(String owner)
    {
        try
        {
            redisTemplate.execute(RELEASE_SCRIPT, List.of(LOCK_KEY), owner);
        }
        catch (Exception exception)
        {
            log.warn("释放数据治理分布式锁失败，锁将按 TTL 自动过期 owner={}", owner, exception);
        }
    }
}
