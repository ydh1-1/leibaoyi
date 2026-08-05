package com.ruoyi.system.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.concurrent.TimeUnit;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;
import com.ruoyi.system.domain.ThunderDevice;
import com.ruoyi.system.domain.ThunderDeviceCredential;
import com.ruoyi.system.exception.ThunderDeviceAuthenticationException;
import com.ruoyi.system.mapper.ThunderDeviceCredentialMapper;
import com.ruoyi.system.mapper.ThunderDeviceMapper;
import com.ruoyi.system.security.ThunderCredentialCrypto;

/** 验证设备签名、Redis 状态消费顺序与重放拒绝。 */
@SuppressWarnings("unchecked")
class ThunderDeviceAuthenticationServiceImplTest
{
    private static final String DEVICE_CODE = "DEVICE-001";
    private static final String NONCE = "abcdefghijklmnop";
    private static final String SECRET = "abcdefghijklmnopqrstuvwxyz-123456";

    private ThunderDeviceAuthenticationServiceImpl service;
    private ThunderDeviceCredentialMapper credentialMapper;
    private ThunderDeviceMapper deviceMapper;
    private StringRedisTemplate redisTemplate;
    private ValueOperations<String, String> values;

    @BeforeEach
    void setUp()
    {
        credentialMapper = org.mockito.Mockito.mock(ThunderDeviceCredentialMapper.class);
        deviceMapper = org.mockito.Mockito.mock(ThunderDeviceMapper.class);
        redisTemplate = org.mockito.Mockito.mock(StringRedisTemplate.class);
        values = org.mockito.Mockito.mock(ValueOperations.class);

        ThunderCredentialCrypto crypto = new ThunderCredentialCrypto();
        byte[] key = "0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8);
        ReflectionTestUtils.setField(crypto, "masterKeyBase64", Base64.getEncoder().encodeToString(key));

        ThunderDeviceCredential credential = new ThunderDeviceCredential();
        credential.setCredentialId(1L);
        credential.setDeviceId(2L);
        credential.setDeviceCode(DEVICE_CODE);
        credential.setKeyVersion("v1");
        credential.setSecretCiphertext(crypto.encrypt(DEVICE_CODE, SECRET));
        when(credentialMapper.selectActiveByDeviceCode(DEVICE_CODE)).thenReturn(credential);

        ThunderDevice device = new ThunderDevice();
        device.setDeviceId(2L);
        device.setDeviceCode(DEVICE_CODE);
        device.setStatus("0");
        when(deviceMapper.selectThunderDeviceById(2L)).thenReturn(device);
        when(redisTemplate.opsForValue()).thenReturn(values);
        when(redisTemplate.execute(any(), anyList(), any())).thenReturn(1L);

        service = new ThunderDeviceAuthenticationServiceImpl();
        ReflectionTestUtils.setField(service, "credentialMapper", credentialMapper);
        ReflectionTestUtils.setField(service, "deviceMapper", deviceMapper);
        ReflectionTestUtils.setField(service, "redisTemplate", redisTemplate);
        ReflectionTestUtils.setField(service, "credentialCrypto", crypto);
        ReflectionTestUtils.setField(service, "allowedClockSkewSeconds", 60L);
        ReflectionTestUtils.setField(service, "nonceTtlSeconds", 180L);
        ReflectionTestUtils.setField(service, "rateLimitPerMinute", 120L);
    }

    @Test
    void acceptsValidSignatureAndConsumesNonce()
    {
        byte[] body = "{\"deviceCode\":\"DEVICE-001\"}".getBytes(StandardCharsets.UTF_8);
        String timestamp = String.valueOf(System.currentTimeMillis() / 1000);
        when(values.setIfAbsent(any(), eq("1"), eq(180L), eq(TimeUnit.SECONDS))).thenReturn(true);

        assertEquals(2L, service.authenticate(DEVICE_CODE, timestamp, NONCE,
                signature(timestamp, NONCE, body), body).getDevice().getDeviceId());
    }

    @Test
    void invalidSignatureDoesNotConsumeNonce()
    {
        byte[] body = "{}".getBytes(StandardCharsets.UTF_8);
        String timestamp = String.valueOf(System.currentTimeMillis() / 1000);
        assertThrows(ThunderDeviceAuthenticationException.class,
                () -> service.authenticate(DEVICE_CODE, timestamp, NONCE, "0".repeat(64), body));
        verify(values, never()).setIfAbsent(any(), any(), any(Long.class), any(TimeUnit.class));
    }

    @Test
    void rejectsReplayedNonce()
    {
        byte[] body = "{}".getBytes(StandardCharsets.UTF_8);
        String timestamp = String.valueOf(System.currentTimeMillis() / 1000);
        when(values.setIfAbsent(any(), eq("1"), eq(180L), eq(TimeUnit.SECONDS))).thenReturn(false);
        assertThrows(ThunderDeviceAuthenticationException.class,
                () -> service.authenticate(DEVICE_CODE, timestamp, NONCE, signature(timestamp, NONCE, body), body));
    }

    private String signature(String timestamp, String nonce, byte[] body)
    {
        try
        {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            mac.update((timestamp + "\n" + nonce + "\n").getBytes(StandardCharsets.UTF_8));
            byte[] digest = mac.doFinal(body);
            StringBuilder hex = new StringBuilder(64);
            for (byte value : digest) hex.append(String.format("%02x", value));
            return hex.toString();
        }
        catch (Exception exception)
        {
            throw new IllegalStateException(exception);
        }
    }
}
