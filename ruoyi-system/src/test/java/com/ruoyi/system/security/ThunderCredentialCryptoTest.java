package com.ruoyi.system.security;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import com.ruoyi.system.domain.ThunderDeviceCredential;

/** 验证设备凭据的随机化加密、解密和设备绑定。 */
class ThunderCredentialCryptoTest
{
    private ThunderCredentialCrypto crypto;

    @BeforeEach
    void setUp()
    {
        crypto = new ThunderCredentialCrypto();
        byte[] key = "0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8);
        ReflectionTestUtils.setField(crypto, "masterKeyBase64", Base64.getEncoder().encodeToString(key));
    }

    /** 相同密钥重复加密应产生不同密文，但均可还原。 */
    @Test
    void encryptsWithRandomIvAndDecrypts()
    {
        String first = crypto.encrypt("DEVICE-001", "abcdefghijklmnopqrstuvwxyz-123456");
        String second = crypto.encrypt("DEVICE-001", "abcdefghijklmnopqrstuvwxyz-123456");
        assertNotEquals(first, second);

        ThunderDeviceCredential credential = credential("DEVICE-001", first);
        assertArrayEquals("abcdefghijklmnopqrstuvwxyz-123456".getBytes(StandardCharsets.UTF_8),
                crypto.decrypt(credential));
    }

    /** 密文绑定设备编号，复制到其他设备后认证必须失败。 */
    @Test
    void rejectsCiphertextMovedToAnotherDevice()
    {
        String ciphertext = crypto.encrypt("DEVICE-001", "abcdefghijklmnopqrstuvwxyz-123456");
        assertThrows(IllegalStateException.class,
                () -> crypto.decrypt(credential("DEVICE-002", ciphertext)));
    }

    private ThunderDeviceCredential credential(String deviceCode, String ciphertext)
    {
        ThunderDeviceCredential credential = new ThunderDeviceCredential();
        credential.setDeviceCode(deviceCode);
        credential.setSecretCiphertext(ciphertext);
        return credential;
    }
}
