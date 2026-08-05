package com.ruoyi.system.service.impl;

import java.util.Date;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.system.domain.ThunderDevice;
import com.ruoyi.system.domain.ThunderDeviceCredential;
import com.ruoyi.system.domain.ThunderStation;
import com.ruoyi.system.domain.dto.ThunderCredentialRotationRequest;
import com.ruoyi.system.domain.dto.ThunderCredentialRotationResult;
import com.ruoyi.system.mapper.ThunderDeviceCredentialMapper;
import com.ruoyi.system.mapper.ThunderDeviceMapper;
import com.ruoyi.system.mapper.ThunderStationMapper;
import com.ruoyi.system.security.ThunderCredentialCrypto;
import com.ruoyi.system.service.IThunderDeviceCredentialService;

/** 在单一事务中完成设备凭据加密、旧版本失效和新版本启用。 */
@Service
public class ThunderDeviceCredentialServiceImpl implements IThunderDeviceCredentialService
{
    @Autowired private ThunderDeviceMapper deviceMapper;
    @Autowired private ThunderStationMapper stationMapper;
    @Autowired private ThunderDeviceCredentialMapper credentialMapper;
    @Autowired private ThunderCredentialCrypto credentialCrypto;

    /**
     * 立即轮换指定设备的共享密钥。
     * @param deviceId 已存在且未停用的设备主键
     * @param request 仅在当前调用栈存活的明文密钥与可选版本号
     * @return 不包含任何密钥材料的轮换回执
     */
    @Override
    @Transactional
    public ThunderCredentialRotationResult rotate(Long deviceId, ThunderCredentialRotationRequest request)
    {
        ThunderDevice device = deviceMapper.selectThunderDeviceByIdForUpdate(deviceId);
        if (device == null || !"0".equals(device.getStatus()))
        {
            throw new IllegalArgumentException("设备不存在或已停用");
        }
        ThunderStation station = stationMapper.selectThunderStationById(device.getStationId());
        if (station == null || !"0".equals(station.getStatus()))
        {
            throw new IllegalArgumentException("设备所属站点不存在或已停用");
        }
        Date validFrom = new Date();
        ThunderDeviceCredential credential = new ThunderDeviceCredential();
        credential.setDeviceId(deviceId);
        credential.setDeviceCode(device.getDeviceCode());
        credential.setSecretCiphertext(credentialCrypto.encrypt(device.getDeviceCode(), request.getSecret()));
        credential.setKeyVersion(request.getKeyVersion() == null || request.getKeyVersion().isBlank()
                ? "v-" + UUID.randomUUID().toString().substring(0, 8) : request.getKeyVersion());
        credential.setEnabled("1");
        credential.setValidFrom(validFrom);
        credentialMapper.disableByDeviceId(deviceId, validFrom);
        credentialMapper.insert(credential);

        ThunderCredentialRotationResult result = new ThunderCredentialRotationResult();
        result.setCredentialId(credential.getCredentialId());
        result.setDeviceId(deviceId);
        result.setDeviceCode(device.getDeviceCode());
        result.setKeyVersion(credential.getKeyVersion());
        result.setValidFrom(validFrom);
        return result;
    }
}
