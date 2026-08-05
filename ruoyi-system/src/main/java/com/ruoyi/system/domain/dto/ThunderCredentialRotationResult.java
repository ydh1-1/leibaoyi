package com.ruoyi.system.domain.dto;

import java.io.Serializable;
import java.util.Date;

/** 设备凭据轮换回执；有意不包含密钥或密文。 */
public class ThunderCredentialRotationResult implements Serializable
{
    private static final long serialVersionUID = 1L;
    private Long credentialId;
    private Long deviceId;
    private String deviceCode;
    private String keyVersion;
    private Date validFrom;

    public Long getCredentialId() { return credentialId; }
    public void setCredentialId(Long credentialId) { this.credentialId = credentialId; }
    public Long getDeviceId() { return deviceId; }
    public void setDeviceId(Long deviceId) { this.deviceId = deviceId; }
    public String getDeviceCode() { return deviceCode; }
    public void setDeviceCode(String deviceCode) { this.deviceCode = deviceCode; }
    public String getKeyVersion() { return keyVersion; }
    public void setKeyVersion(String keyVersion) { this.keyVersion = keyVersion; }
    public Date getValidFrom() { return validFrom; }
    public void setValidFrom(Date validFrom) { this.validFrom = validFrom; }
}
