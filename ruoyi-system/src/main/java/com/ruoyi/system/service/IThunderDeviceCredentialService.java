package com.ruoyi.system.service;

import com.ruoyi.system.domain.dto.ThunderCredentialRotationRequest;
import com.ruoyi.system.domain.dto.ThunderCredentialRotationResult;

/** 管理设备认证凭据生命周期，不暴露数据库密文。 */
public interface IThunderDeviceCredentialService
{
    ThunderCredentialRotationResult rotate(Long deviceId, ThunderCredentialRotationRequest request);
}
