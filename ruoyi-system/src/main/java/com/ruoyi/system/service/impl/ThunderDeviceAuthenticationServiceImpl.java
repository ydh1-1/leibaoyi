package com.ruoyi.system.service.impl;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import com.ruoyi.system.domain.ThunderDevice;
import com.ruoyi.system.domain.ThunderDeviceCredential;
import com.ruoyi.system.domain.dto.ThunderAuthenticatedRequest;
import com.ruoyi.system.exception.ThunderDeviceAuthenticationException;
import com.ruoyi.system.mapper.ThunderDeviceCredentialMapper;
import com.ruoyi.system.mapper.ThunderDeviceMapper;
import com.ruoyi.system.security.ThunderCredentialCrypto;
import com.ruoyi.system.service.IThunderDeviceAuthenticationService;

/**
 * 基于 HMAC-SHA256 的设备认证实现。
 * <p>签名原文为 timestamp + 换行 + nonce + 换行 + 原始请求体。Nonce 与分钟速率
 * 计数使用 Redis 原子操作，因此多实例部署时仍能阻止重放和超限请求。</p>
 */
@Service
public class ThunderDeviceAuthenticationServiceImpl implements IThunderDeviceAuthenticationService
{
    private static final Logger log = LoggerFactory.getLogger(ThunderDeviceAuthenticationServiceImpl.class);
    private static final Pattern DEVICE_CODE = Pattern.compile("[A-Za-z0-9._:-]{1,32}");
    private static final Pattern TIMESTAMP = Pattern.compile("[0-9]{10,13}");
    private static final Pattern NONCE = Pattern.compile("[A-Za-z0-9_-]{16,128}");
    private static final Pattern SIGNATURE = Pattern.compile("[0-9A-Fa-f]{64}");
    private static final DefaultRedisScript<Long> RATE_LIMIT_SCRIPT = new DefaultRedisScript<>(
            "local value=redis.call('INCR',KEYS[1]); "
            + "if value==1 then redis.call('EXPIRE',KEYS[1],ARGV[1]); end; return value;", Long.class);
    @Autowired private ThunderDeviceCredentialMapper credentialMapper;
    @Autowired private ThunderDeviceMapper deviceMapper;
    @Autowired private StringRedisTemplate redisTemplate;
    @Autowired private ThunderCredentialCrypto credentialCrypto;

    @Value("${thunder.security.request-clock-skew-seconds:60}")
    private long allowedClockSkewSeconds;
    @Value("${thunder.security.nonce-ttl-seconds:180}")
    private long nonceTtlSeconds;
    @Value("${thunder.security.rate-limit-per-minute:120}")
    private long rateLimitPerMinute;

    private final Clock clock = Clock.systemUTC();

    @Override
    public ThunderAuthenticatedRequest authenticate(String deviceCode, String timestampHeader,
            String nonce, String signatureHex, byte[] rawBody)
    {
        if (isBlank(deviceCode) || isBlank(timestampHeader) || isBlank(nonce) || isBlank(signatureHex)
                || rawBody == null || !DEVICE_CODE.matcher(deviceCode).matches()
                || !TIMESTAMP.matcher(timestampHeader).matches() || !NONCE.matcher(nonce).matches()
                || !SIGNATURE.matcher(signatureHex).matches())
        {
            throw ThunderDeviceAuthenticationException.rejected();
        }
        long timestamp = parseTimestamp(timestampHeader);
        long now = clock.instant().getEpochSecond();
        if (timestamp < now - allowedClockSkewSeconds || timestamp > now + allowedClockSkewSeconds)
        {
            log.warn("拒绝过期设备报文 deviceCode={} timestamp={}", deviceCode, timestamp);
            throw ThunderDeviceAuthenticationException.rejected();
        }
        ThunderDeviceCredential credential = credentialMapper.selectActiveByDeviceCode(deviceCode);
        if (credential == null)
        {
            log.warn("拒绝无有效凭据的设备报文 deviceCode={}", deviceCode);
            throw ThunderDeviceAuthenticationException.rejected();
        }
        byte[] secret;
        try
        {
            secret = credentialCrypto.decrypt(credential);
        }
        catch (IllegalStateException exception)
        {
            log.error("设备凭据解密失败 credentialId={} keyVersion={}",
                    credential.getCredentialId(), credential.getKeyVersion(), exception);
            throw ThunderDeviceAuthenticationException.rejected();
        }
        try
        {
            byte[] prefix = (timestampHeader + "\n" + nonce + "\n").getBytes(StandardCharsets.UTF_8);
            byte[] expected = hmac(secret, prefix, rawBody);
            byte[] supplied = decodeHex(signatureHex);
            if (!MessageDigest.isEqual(expected, supplied))
            {
                log.warn("拒绝签名不匹配的设备报文 deviceCode={}", deviceCode);
                throw ThunderDeviceAuthenticationException.rejected();
            }
            // 只有签名正确的请求才消耗设备自身的速率额度和 Nonce，避免攻击者借此阻断合法设备。
            claimNonce(deviceCode, nonce);
            applyRateLimit(deviceCode);
            ThunderDevice device = deviceMapper.selectThunderDeviceById(credential.getDeviceId());
            if (device == null || !"0".equals(device.getStatus()))
            {
                throw ThunderDeviceAuthenticationException.rejected();
            }
            return new ThunderAuthenticatedRequest(device, sha256Hex(rawBody));
        }
        finally
        {
            java.util.Arrays.fill(secret, (byte) 0);
        }
    }

    private long parseTimestamp(String value)
    {
        try
        {
            return Long.parseLong(value);
        }
        catch (NumberFormatException exception)
        {
            throw ThunderDeviceAuthenticationException.rejected();
        }
    }

    private void claimNonce(String deviceCode, String nonce)
    {
        Boolean claimed = redisTemplate.opsForValue().setIfAbsent(
                "thunder:ingest:nonce:" + deviceCode + ":" + nonce, "1", nonceTtlSeconds, TimeUnit.SECONDS);
        if (!Boolean.TRUE.equals(claimed))
        {
            log.warn("拒绝重放设备报文 deviceCode={}", deviceCode);
            throw ThunderDeviceAuthenticationException.rejected();
        }
    }

    private void applyRateLimit(String deviceCode)
    {
        long minute = clock.instant().getEpochSecond() / 60;
        String key = "thunder:ingest:rate:" + deviceCode + ":" + minute;
        Long count = redisTemplate.execute(RATE_LIMIT_SCRIPT, java.util.List.of(key), "120");
        if (count != null && count > rateLimitPerMinute)
        {
            log.warn("拒绝超过速率限制的设备报文 deviceCode={} count={}", deviceCode, count);
            throw ThunderDeviceAuthenticationException.rateLimited();
        }
    }

    private static byte[] hmac(byte[] secret, byte[] prefix, byte[] body)
    {
        try
        {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            mac.update(prefix);
            return mac.doFinal(body);
        }
        catch (Exception exception)
        {
            throw new IllegalStateException("HMAC-SHA256 不可用", exception);
        }
    }

    private static byte[] decodeHex(String value)
    {
        if (value.length() != 64) return new byte[0];
        ByteBuffer buffer = ByteBuffer.allocate(32);
        try
        {
            for (int i = 0; i < value.length(); i += 2)
            {
                buffer.put((byte) Integer.parseInt(value.substring(i, i + 2), 16));
            }
            return buffer.array();
        }
        catch (NumberFormatException exception)
        {
            return new byte[0];
        }
    }

    private static String sha256Hex(byte[] value)
    {
        try
        {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value);
            StringBuilder result = new StringBuilder(64);
            for (byte b : digest) result.append(String.format("%02x", b));
            return result.toString();
        }
        catch (Exception exception)
        {
            throw new IllegalStateException("SHA-256 不可用", exception);
        }
    }

    private static boolean isBlank(String value)
    {
        return value == null || value.isBlank();
    }
}
