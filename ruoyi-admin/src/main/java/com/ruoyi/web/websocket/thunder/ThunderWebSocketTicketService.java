package com.ruoyi.web.websocket.thunder;

import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import com.ruoyi.common.utils.uuid.IdUtils;

/**
 * 为浏览器 WebSocket 握手签发 Redis 共享的一次性短期票据。
 * <p>票据可在任意应用实例消费，原子 get-and-delete 保证只能使用一次，避免负载均衡导致失效。</p>
 */
@Service
public class ThunderWebSocketTicketService
{
    public static final long TICKET_TTL_SECONDS = 30L;
    private static final String KEY_PREFIX = "thunder:websocket:ticket:";
    private static final java.util.regex.Pattern TICKET = java.util.regex.Pattern.compile("[0-9a-fA-F]{32}");

    @Autowired private StringRedisTemplate redisTemplate;

    /** 输入已认证用户 ID，输出 30 秒内有效且只能消费一次的随机票据。 */
    public String issue(Long userId)
    {
        if (userId == null) throw new IllegalArgumentException("用户 ID 不能为空");
        String ticket = IdUtils.fastSimpleUUID();
        redisTemplate.opsForValue().set(KEY_PREFIX + ticket, String.valueOf(userId),
                TICKET_TTL_SECONDS, TimeUnit.SECONDS);
        return ticket;
    }

    /** 输入浏览器票据，输出绑定用户 ID；无效、过期或已使用时返回 null。 */
    public Long consume(String ticket)
    {
        if (ticket == null || !TICKET.matcher(ticket).matches()) return null;
        String userId = redisTemplate.opsForValue().getAndDelete(KEY_PREFIX + ticket);
        if (userId == null) return null;
        try
        {
            return Long.valueOf(userId);
        }
        catch (NumberFormatException exception)
        {
            return null;
        }
    }
}
