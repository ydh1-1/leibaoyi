package com.ruoyi.system.service;

import com.ruoyi.system.domain.dto.ThunderAuthenticatedRequest;

/** 验证真实设备报文的身份、完整性、时效、防重放和速率限制。 */
public interface IThunderDeviceAuthenticationService
{
    /**
     * 验证设备请求。
     * @param deviceCode 请求体中的设备编码
     * @param timestampHeader UTC Unix 秒请求头
     * @param nonce 一次性随机数
     * @param signatureHex HMAC-SHA256 十六进制签名
     * @param rawBody 原始 UTF-8 请求体，必须与设备签名时的字节完全一致
     * @return 可信设备上下文和请求摘要
     */
    ThunderAuthenticatedRequest authenticate(String deviceCode, String timestampHeader,
            String nonce, String signatureHex, byte[] rawBody);
}
