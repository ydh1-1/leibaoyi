package com.ruoyi.system.security;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import com.ruoyi.system.domain.ThunderDeviceCredential;

/**
 * 设备共享密钥的统一 AES-256-GCM 封装。
 * <p>设备编号作为附加认证数据，阻止数据库中的密文被复制到另一台设备后继续使用。</p>
 */
@Component
public class ThunderCredentialCrypto
{
    private static final int IV_BYTES = 12;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    @Value("${thunder.security.credential-master-key-base64:}")
    private String masterKeyBase64;

    /**
     * 加密即将入库的设备密钥。
     * @param deviceCode 密文绑定的设备编号
     * @param rawSecret 设备侧共享密钥，调用方不得记录或持久化明文
     * @return Base64 编码的 IV 与 GCM 密文
     */
    public String encrypt(String deviceCode, String rawSecret)
    {
        byte[] plain = rawSecret.getBytes(StandardCharsets.UTF_8);
        try
        {
            byte[] iv = new byte[IV_BYTES];
            SECURE_RANDOM.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, masterKey(), new GCMParameterSpec(128, iv));
            cipher.updateAAD(deviceCode.getBytes(StandardCharsets.UTF_8));
            byte[] encrypted = cipher.doFinal(plain);
            byte[] packed = new byte[iv.length + encrypted.length];
            System.arraycopy(iv, 0, packed, 0, iv.length);
            System.arraycopy(encrypted, 0, packed, iv.length, encrypted.length);
            return Base64.getEncoder().encodeToString(packed);
        }
        catch (Exception exception)
        {
            throw new IllegalStateException("设备凭据加密失败", exception);
        }
        finally
        {
            Arrays.fill(plain, (byte) 0);
        }
    }

    /**
     * 解密认证计算所需的设备密钥；调用方使用后必须覆盖返回数组。
     * @param credential 已从数据库选出的有效凭据
     * @return 仅供本次 HMAC 校验使用的明文字节
     */
    public byte[] decrypt(ThunderDeviceCredential credential)
    {
        try
        {
            byte[] packed = Base64.getDecoder().decode(credential.getSecretCiphertext());
            if (packed.length <= IV_BYTES)
            {
                throw new IllegalStateException("设备凭据密文格式错误");
            }
            byte[] iv = Arrays.copyOfRange(packed, 0, IV_BYTES);
            byte[] ciphertext = Arrays.copyOfRange(packed, IV_BYTES, packed.length);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, masterKey(), new GCMParameterSpec(128, iv));
            cipher.updateAAD(credential.getDeviceCode().getBytes(StandardCharsets.UTF_8));
            return cipher.doFinal(ciphertext);
        }
        catch (Exception exception)
        {
            throw new IllegalStateException("设备凭据解密失败", exception);
        }
    }

    /** 校验运行时主密钥是否为 32 字节 Base64，可供生产启动检查复用。 */
    public void validateConfiguration()
    {
        masterKey();
    }

    private SecretKeySpec masterKey()
    {
        try
        {
            byte[] key = Base64.getDecoder().decode(masterKeyBase64);
            if (key.length != 32)
            {
                throw new IllegalStateException("设备凭据主密钥必须为 32 字节 Base64");
            }
            return new SecretKeySpec(key, "AES");
        }
        catch (IllegalArgumentException exception)
        {
            throw new IllegalStateException("设备凭据主密钥不是有效 Base64", exception);
        }
    }
}
