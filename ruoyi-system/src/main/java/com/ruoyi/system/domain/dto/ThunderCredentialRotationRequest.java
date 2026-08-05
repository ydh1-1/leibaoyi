package com.ruoyi.system.domain.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** 管理员提交的设备凭据轮换请求；对象内容禁止写入日志。 */
public class ThunderCredentialRotationRequest implements Serializable
{
    private static final long serialVersionUID = 1L;

    @NotBlank @Size(min = 32, max = 256)
    private String secret;
    @Pattern(regexp = "[A-Za-z0-9._-]{1,32}")
    private String keyVersion;

    public String getSecret() { return secret; }
    public void setSecret(String secret) { this.secret = secret; }
    public String getKeyVersion() { return keyVersion; }
    public void setKeyVersion(String keyVersion) { this.keyVersion = keyVersion; }
}
