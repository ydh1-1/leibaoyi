package com.ruoyi.system.mapper;

import com.ruoyi.system.domain.ThunderDeviceCredential;

/** 读取当前有效的设备认证凭据。 */
public interface ThunderDeviceCredentialMapper
{
    ThunderDeviceCredential selectActiveByDeviceCode(String deviceCode);
    /** 停用设备当前所有有效凭据，并记录统一失效时间。 */
    int disableByDeviceId(@org.apache.ibatis.annotations.Param("deviceId") Long deviceId,
            @org.apache.ibatis.annotations.Param("validUntil") java.util.Date validUntil);
    int insert(ThunderDeviceCredential credential);
}
