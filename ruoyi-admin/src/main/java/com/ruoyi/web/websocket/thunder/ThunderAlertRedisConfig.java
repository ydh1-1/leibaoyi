package com.ruoyi.web.websocket.thunder;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

/** 雷暴告警跨实例 WebSocket 广播的 Redis 订阅配置。 */
@Configuration
public class ThunderAlertRedisConfig
{
    /** 创建独立监听容器并订阅固定低基数 Topic。 */
    @Bean
    public RedisMessageListenerContainer thunderAlertRedisMessageListenerContainer(
            RedisConnectionFactory connectionFactory, ThunderAlertRedisSubscriber subscriber)
    {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);
        container.addMessageListener(subscriber, new ChannelTopic(ThunderAlertRedisSubscriber.CHANNEL));
        return container;
    }
}
