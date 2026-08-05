package com.ruoyi.web.websocket.thunder;

import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.stereotype.Component;

/** 将 Redis 广播的告警事件转发给当前应用实例上的 WebSocket 会话。 */
@Component
public class ThunderAlertRedisSubscriber implements MessageListener
{
    public static final String CHANNEL = "thunder:alert:websocket";
    private static final Logger log = LoggerFactory.getLogger(ThunderAlertRedisSubscriber.class);

    @Autowired private ThunderMonitorWebSocketHandler webSocketHandler;

    /** 输入 Redis 消息字节，无返回值；解析失败只影响当前广播，不中断订阅线程。 */
    @Override
    public void onMessage(Message message, byte[] pattern)
    {
        try
        {
            webSocketHandler.pushAlertEvent(new String(message.getBody(), StandardCharsets.UTF_8));
        }
        catch (Exception exception)
        {
            log.error("转发 Redis 雷暴告警事件失败", exception);
        }
    }
}
