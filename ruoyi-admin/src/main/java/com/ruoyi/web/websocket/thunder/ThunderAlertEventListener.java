package com.ruoyi.web.websocket.thunder;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.redis.core.StringRedisTemplate;
import com.alibaba.fastjson2.JSON;
import com.ruoyi.system.domain.SysNotice;
import com.ruoyi.system.domain.ThunderAlert;
import com.ruoyi.system.domain.ThunderAlertOutbox;
import com.ruoyi.system.mapper.SysNoticeMapper;
import com.ruoyi.system.mapper.ThunderNotificationDeliveryMapper;
import com.ruoyi.system.service.ThunderAlertChannel;

/**
 * 雷暴告警站内通道。
 * <p>由可靠 Outbox 投递器调用，执行两类副作用：</p>
 * <ul>
 *   <li>通过 Redis Topic 向所有应用实例的监控 WebSocket 客户端广播状态事件；</li>
 *   <li>新告警/升级告警时写入 RuoYi 站内信 sys_notice，实现消息通知。</li>
 * </ul>
 */
@Component
public class ThunderAlertEventListener implements ThunderAlertChannel
{
    private static final Logger log = LoggerFactory.getLogger(ThunderAlertEventListener.class);

    @Autowired private SysNoticeMapper sysNoticeMapper;
    @Autowired private ThunderNotificationDeliveryMapper deliveryMapper;
    @Autowired private StringRedisTemplate redisTemplate;

    @Override
    public String getChannelCode() { return "INTERNAL"; }

    /**
     * 使用 outboxId 作为幂等键投递 WebSocket 和站内信；站内信及投递台账在同一事务中提交。
     */
    @Override
    @Transactional
    public void deliver(ThunderAlertOutbox outbox, ThunderAlert alert)
    {
        if (outbox == null || alert == null) return;
        if (deliveryMapper.insertProcessing(outbox.getOutboxId(), getChannelCode()) == 0) return;
        // 1. WebSocket 实时推送（含新告警、升级、解除）
        redisTemplate.convertAndSend(ThunderAlertRedisSubscriber.CHANNEL,
                JSON.toJSONString(buildWebSocketPayload(outbox, alert)));
        // 2. 站内信通知：新告警与升级告警通知，解除静默
        if ("NEW".equals(outbox.getEventAction()) || "ESCALATE".equals(outbox.getEventAction()))
        {
            SysNotice notice = new SysNotice();
            notice.setNoticeTitle("【雷暴预警】" + alert.getLevelName() + "告警");
            notice.setNoticeType("1");
            notice.setNoticeContent(buildNoticeContent(alert));
            notice.setStatus("0");
            notice.setCreateBy("system");
            notice.setRemark("thunder-outbox-" + outbox.getOutboxId());
            sysNoticeMapper.insertNotice(notice);
        }
        deliveryMapper.markSucceeded(outbox.getOutboxId(), getChannelCode());
    }

    private java.util.Map<String, Object> buildWebSocketPayload(ThunderAlertOutbox outbox, ThunderAlert alert)
    {
        java.util.Map<String, Object> payload = new java.util.LinkedHashMap<>();
        payload.put("type", "alert");
        payload.put("action", outbox.getEventAction());
        payload.put("eventId", outbox.getOutboxId());
        payload.put("alert", alert);
        payload.put("generatedAt", new java.util.Date());
        return payload;
    }

    private String buildNoticeContent(ThunderAlert alert)
    {
        StringBuilder sb = new StringBuilder();
        sb.append("站点：").append(alert.getStationName()).append("\n");
        sb.append("等级：").append(alert.getLevelName()).append("\n");
        sb.append("类型：").append(alert.getAlarmType()).append("\n");
        sb.append("内容：").append(alert.getAlarmContent());
        return sb.toString();
    }
}
