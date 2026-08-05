package com.ruoyi.system.domain;

import java.util.Date;

/**
 * 雷暴设备认证凭据。
 * <p>数据库仅保存 AES-GCM 密文；解密主密钥必须由环境变量或外部密钥系统注入。</p>
 */
public class ThunderDeviceCredential
{
    private Long credentialId;
    private Long deviceId;
    private String deviceCode;
    private String secretCiphertext;
    private String keyVersion;
    private String enabled;
    private Date validFrom;
    private Date validUntil;

    public Long getCredentialId() { return credentialId; }
    public void setCredentialId(Long credentialId) { this.credentialId = credentialId; }
    public Long getDeviceId() { return deviceId; }
    public void setDeviceId(Long deviceId) { this.deviceId = deviceId; }
    public String getDeviceCode() { return deviceCode; }
    public void setDeviceCode(String deviceCode) { this.deviceCode = deviceCode; }
    public String getSecretCiphertext() { return secretCiphertext; }
    public void setSecretCiphertext(String secretCiphertext) { this.secretCiphertext = secretCiphertext; }
    public String getKeyVersion() { return keyVersion; }
    public void setKeyVersion(String keyVersion) { this.keyVersion = keyVersion; }
    public String getEnabled() { return enabled; }
    public void setEnabled(String enabled) { this.enabled = enabled; }
    public Date getValidFrom() { return validFrom; }
    public void setValidFrom(Date validFrom) { this.validFrom = validFrom; }
    public Date getValidUntil() { return validUntil; }
    public void setValidUntil(Date validUntil) { this.validUntil = validUntil; }
}
