package com.ruoyi.web.controller.thunder;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import jakarta.validation.Valid;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.domain.ThunderDevice;
import com.ruoyi.system.domain.dto.ThunderCredentialRotationRequest;
import com.ruoyi.system.service.IThunderDeviceService;
import com.ruoyi.system.service.IThunderDeviceCredentialService;

@RestController
@RequestMapping("/thunder/device")
public class ThunderDeviceController extends BaseController
{
    @Autowired private IThunderDeviceService service;
    @Autowired private IThunderDeviceCredentialService credentialService;

    @PreAuthorize("@ss.hasPermi('thunder:device:list')")
    @GetMapping("/list")
    public TableDataInfo list(ThunderDevice device)
    {
        startPage();
        List<ThunderDevice> list = service.selectList(device);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('thunder:device:query')")
    @GetMapping("/{deviceId}")
    public AjaxResult getInfo(@PathVariable Long deviceId) { return success(service.selectById(deviceId)); }

    @PreAuthorize("@ss.hasPermi('thunder:device:add')")
    @Log(title = "雷暴监测设备", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Valid @RequestBody ThunderDevice device)
    {
        device.setCreateBy(getUsername());
        return toAjax(service.insert(device));
    }

    @PreAuthorize("@ss.hasPermi('thunder:device:edit')")
    @Log(title = "雷暴监测设备", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@Valid @RequestBody ThunderDevice device)
    {
        device.setUpdateBy(getUsername());
        return toAjax(service.update(device));
    }

    /** 立即轮换设备接入密钥；审计只记录动作，不保存请求体或响应体中的敏感上下文。 */
    @PreAuthorize("@ss.hasPermi('thunder:device:credential')")
    @Log(title = "雷暴设备凭据轮换", businessType = BusinessType.UPDATE,
            isSaveRequestData = false, isSaveResponseData = false)
    @PostMapping("/{deviceId}/credential")
    public AjaxResult rotateCredential(@PathVariable Long deviceId,
            @Valid @RequestBody ThunderCredentialRotationRequest request)
    {
        return success(credentialService.rotate(deviceId, request));
    }
}
