package com.ruoyi.system.domain.dto;

import com.ruoyi.system.domain.ThunderDevice;

/** 已通过设备签名、时效、重放和限流校验的请求上下文。 */
public class ThunderAuthenticatedRequest
{
    private final ThunderDevice device;
    private final String requestHash;

    public ThunderAuthenticatedRequest(ThunderDevice device, String requestHash)
    {
        this.device = device;
        this.requestHash = requestHash;
    }

    public ThunderDevice getDevice() { return device; }
    public String getRequestHash() { return requestHash; }
}
