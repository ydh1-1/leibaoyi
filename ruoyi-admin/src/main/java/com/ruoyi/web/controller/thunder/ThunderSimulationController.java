package com.ruoyi.web.controller.thunder;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.context.annotation.Profile;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.service.IThunderSimulationService;

/** 仅在非生产开发/模拟 Profile 暴露的雷暴过程模拟控制接口。 */
@RestController
@Profile("!prod & (dev | simulation)")
@RequestMapping("/thunder/simulation")
@PreAuthorize("@ss.hasRole('admin')")
public class ThunderSimulationController extends BaseController
{
    @Autowired private IThunderSimulationService service;

    @GetMapping("/status")
    public AjaxResult status() { return success(service.status()); }

    @Log(title = "启动雷暴模拟", businessType = BusinessType.UPDATE)
    @PostMapping("/start")
    public AjaxResult start() { return success(service.start()); }

    @Log(title = "暂停雷暴模拟", businessType = BusinessType.UPDATE)
    @PostMapping("/pause")
    public AjaxResult pause() { return success(service.pause()); }

    @Log(title = "重置雷暴模拟", businessType = BusinessType.UPDATE)
    @PostMapping("/reset")
    public AjaxResult reset() { return success(service.reset()); }

    @Log(title = "强制雷暴危险态", businessType = BusinessType.UPDATE)
    @PostMapping("/force-danger")
    public AjaxResult forceDanger() { return success(service.forceDanger()); }
}
