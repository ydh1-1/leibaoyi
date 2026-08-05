package com.ruoyi.web.websocket.thunder;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import com.ruoyi.framework.config.properties.EnterpriseWebSecurityProperties;

/** 雷暴综合监控 WebSocket 端点。 */
@Configuration
@EnableWebSocket
public class ThunderMonitorWebSocketConfig implements WebSocketConfigurer
{
    @Autowired private ThunderMonitorWebSocketHandler handler;
    @Autowired private ThunderMonitorHandshakeInterceptor handshakeInterceptor;
    @Autowired private EnterpriseWebSecurityProperties webSecurity;

    /** 注册监控端点，并复用 HTTP 层同一份可信来源配置。 */
    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry)
    {
        registry.addHandler(handler, "/websocket/thunder/monitor")
                .addInterceptors(handshakeInterceptor)
                .setAllowedOriginPatterns(webSecurity.getCorsAllowedOriginPatterns().toArray(String[]::new));
    }
}
