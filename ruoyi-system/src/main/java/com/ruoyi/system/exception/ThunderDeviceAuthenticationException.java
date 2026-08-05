package com.ruoyi.system.exception;

/**
 * 设备认证失败异常。
 * <p>对外始终返回统一描述，详细原因只进入安全日志，避免帮助攻击者枚举设备或凭据。</p>
 */
public class ThunderDeviceAuthenticationException extends RuntimeException
{
    private static final long serialVersionUID = 1L;
    private final boolean rateLimited;

    private ThunderDeviceAuthenticationException(String message, boolean rateLimited)
    {
        super(message);
        this.rateLimited = rateLimited;
    }

    public static ThunderDeviceAuthenticationException rejected()
    {
        return new ThunderDeviceAuthenticationException("设备认证失败", false);
    }

    /** 只有签名已经验证成功后才可使用该类型，避免匿名攻击者枚举设备状态。 */
    public static ThunderDeviceAuthenticationException rateLimited()
    {
        return new ThunderDeviceAuthenticationException("设备请求超过速率限制", true);
    }

    public boolean isRateLimited() { return rateLimited; }
}
