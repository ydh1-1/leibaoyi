package com.ruoyi.web.controller.thunder;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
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
import com.ruoyi.system.domain.ThunderStation;
import com.ruoyi.system.service.IThunderStationService;

@RestController
@RequestMapping("/thunder/station")
public class ThunderStationController extends BaseController
{
    @Autowired private IThunderStationService service;

    @PreAuthorize("@ss.hasPermi('thunder:station:list')")
    @GetMapping("/list")
    public TableDataInfo list(ThunderStation station)
    {
        startPage();
        List<ThunderStation> list = service.selectList(station);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('thunder:station:query')")
    @GetMapping("/{stationId}")
    public AjaxResult getInfo(@PathVariable Long stationId) { return success(service.selectById(stationId)); }

    @PreAuthorize("@ss.hasPermi('thunder:station:add')")
    @Log(title = "雷暴监测站", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Valid @RequestBody ThunderStation station)
    {
        station.setCreateBy(getUsername());
        if (station.getStatus() == null) station.setStatus("0");
        return toAjax(service.insert(station));
    }

    @PreAuthorize("@ss.hasPermi('thunder:station:edit')")
    @Log(title = "雷暴监测站", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@Valid @RequestBody ThunderStation station)
    {
        station.setUpdateBy(getUsername());
        return toAjax(service.update(station));
    }

    @PreAuthorize("@ss.hasPermi('thunder:station:remove')")
    @Log(title = "雷暴监测站", businessType = BusinessType.DELETE)
    @DeleteMapping("/{stationId}")
    public AjaxResult remove(@PathVariable Long stationId)
    {
        return toAjax(service.delete(stationId));
    }
}
