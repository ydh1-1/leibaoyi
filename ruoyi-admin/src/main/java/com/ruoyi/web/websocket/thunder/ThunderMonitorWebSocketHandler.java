package com.ruoyi.web.websocket.thunder;

import java.io.IOException;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.system.service.IThunderMonitorService;

/** 按客户端所选站点和设备推送完整监控快照。 */
@Component
public class ThunderMonitorWebSocketHandler extends TextWebSocketHandler
{
    private static final Logger log = LoggerFactory.getLogger(ThunderMonitorWebSocketHandler.class);
    private static final int SEND_TIME_LIMIT_MS = 10000;
    private static final int BUFFER_SIZE_BYTES = 1024 * 1024;

    @Autowired private IThunderMonitorService monitorService;

    @Value("${thunder.websocket.events-minutes:10}")
    private int eventsMinutes;

    @Value("${thunder.websocket.trend-minutes:30}")
    private int trendMinutes;
    @Value("${thunder.websocket.max-client-message-bytes:4096}")
    private int maxClientMessageBytes;

    private final Map<String, ClientContext> clients = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session)
    {
        WebSocketSession concurrentSession = new ConcurrentWebSocketSessionDecorator(
                session, SEND_TIME_LIMIT_MS, BUFFER_SIZE_BYTES);
        ClientContext client = new ClientContext(concurrentSession);
        clients.put(session.getId(), client);
        sendSnapshot(client, monitorService.overview());
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message)
    {
        ClientContext client = clients.get(session.getId());
        if (client == null)
        {
            return;
        }
        if (message.getPayloadLength() > maxClientMessageBytes)
        {
            closeClient(session, CloseStatus.POLICY_VIOLATION);
            return;
        }
        try
        {
            JSONObject request = JSON.parseObject(message.getPayload());
            Long stationId = request.getLong("stationId");
            Long deviceId = request.getLong("deviceId");
            if ((stationId != null && stationId <= 0) || (deviceId != null && deviceId <= 0))
            {
                closeClient(session, CloseStatus.BAD_DATA);
                return;
            }
            if (request.containsKey("stationId")) client.stationId = stationId;
            if (request.containsKey("deviceId")) client.deviceId = deviceId;
            sendSnapshot(client, monitorService.overview());
        }
        catch (Exception exception)
        {
            log.debug("拒绝无效雷暴 WebSocket 控制消息 session={}", session.getId());
            closeClient(session, CloseStatus.BAD_DATA);
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status)
    {
        clients.remove(session.getId());
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception)
    {
        closeClient(session, CloseStatus.SERVER_ERROR);
    }

    @Scheduled(fixedDelayString = "${thunder.websocket.push-interval:2000}")
    public void pushSnapshots()
    {
        if (clients.isEmpty())
        {
            return;
        }
        Map<String, Object> overview;
        try
        {
            overview = monitorService.overview();
        }
        catch (Exception exception)
        {
            log.warn("生成雷暴监控概览推送失败", exception);
            return;
        }
        clients.forEach((sessionId, client) -> sendSnapshot(client, overview));
    }

    private void sendSnapshot(ClientContext client, Map<String, Object> overview)
    {
        if (!client.session.isOpen())
        {
            clients.remove(client.session.getId(), client);
            return;
        }
        try
        {
            Map<String, Object> snapshot = new LinkedHashMap<>();
            snapshot.put("type", "snapshot");
            snapshot.put("generatedAt", new Date());
            snapshot.put("overview", overview);
            snapshot.put("stationId", client.stationId);
            snapshot.put("deviceId", client.deviceId);
            if (client.stationId != null)
            {
                snapshot.put("events", monitorService.events(client.stationId, eventsMinutes));
            }
            if (client.deviceId != null)
            {
                snapshot.put("trend", monitorService.trend(client.deviceId, trendMinutes));
            }
            client.session.sendMessage(new TextMessage(JSON.toJSONString(snapshot, "yyyy-MM-dd HH:mm:ss")));
        }
        catch (Exception exception)
        {
            log.warn("推送雷暴监控快照失败，session={}", client.session.getId(), exception);
            clients.remove(client.session.getId(), client);
        }
    }

    /**
     * 事件式推送：新告警/升级/解除时由 {@link ThunderAlertEventListener} 触发。
     * <p>区别于每 2 秒的轮询快照，事件推送是即时、有语义的（type=alert），
     * 前端可据此弹出提示、声音报警、高亮告警卡片。</p>
     */
    public void pushAlertEvent(String payload)
    {
        if (clients.isEmpty() || payload == null)
        {
            return;
        }
        TextMessage message;
        try
        {
            message = new TextMessage(payload);
        }
        catch (Exception exception)
        {
            log.warn("构建告警推送消息失败", exception);
            return;
        }
        clients.forEach((sessionId, client) ->
        {
            if (!client.session.isOpen())
            {
                clients.remove(client.session.getId(), client);
                return;
            }
            try
            {
                client.session.sendMessage(message);
            }
            catch (Exception exception)
            {
                log.warn("推送雷暴告警事件失败，session={}", client.session.getId(), exception);
                clients.remove(client.session.getId(), client);
            }
        });
    }

    /** 移除并尽力关闭单个客户端，不让关闭异常干扰其他会话。 */
    private void closeClient(WebSocketSession session, CloseStatus status)
    {
        clients.remove(session.getId());
        try
        {
            if (session.isOpen()) session.close(status);
        }
        catch (IOException closeException)
        {
            log.debug("关闭雷暴监控 WebSocket 失败", closeException);
        }
    }

    private static class ClientContext
    {
        private final WebSocketSession session;
        private volatile Long stationId;
        private volatile Long deviceId;

        private ClientContext(WebSocketSession session)
        {
            this.session = session;
        }
    }
}
