package com.ruoyi.web.monitoring;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.stereotype.Component;
import com.ruoyi.system.mapper.ThunderAlertOutboxMapper;
import com.ruoyi.system.mapper.ThunderDeviceMapper;

/**
 * 雷暴核心依赖健康指示器。
 * <p>数据库或 Redis 不可用会使接入鉴权、状态机或可靠通知失效，因此标记为 DOWN；
 * 死信数量作为告警详情暴露，但不通过重启服务来掩盖业务投递故障。</p>
 */
@Component("thunder")
public class ThunderHealthIndicator implements HealthIndicator
{
    private static final Logger log = LoggerFactory.getLogger(ThunderHealthIndicator.class);

    @Autowired private ThunderDeviceMapper deviceMapper;
    @Autowired private ThunderAlertOutboxMapper outboxMapper;
    @Autowired private RedisConnectionFactory redisConnectionFactory;

    /** 检查数据库查询、Outbox 积压和 Redis PING，不修改任何外部状态。 */
    @Override
    public Health health()
    {
        try
        {
            int deviceCount = deviceMapper.countDevices();
            int pending = outboxMapper.countByStatus("PENDING") + outboxMapper.countByStatus("RETRY");
            int dead = outboxMapper.countByStatus("DEAD");
            try (RedisConnection connection = redisConnectionFactory.getConnection())
            {
                String pong = connection.ping();
                if (pong == null)
                {
                    throw new IllegalStateException("Redis PING 未返回结果");
                }
            }
            return Health.up().withDetail("devices", deviceCount)
                    .withDetail("outboxPending", pending).withDetail("outboxDead", dead).build();
        }
        catch (Exception exception)
        {
            log.error("雷暴核心依赖健康检查失败", exception);
            return Health.down().withDetail("reason", "database_or_redis_unavailable").build();
        }
    }
}
