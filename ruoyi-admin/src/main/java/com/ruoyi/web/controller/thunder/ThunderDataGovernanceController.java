package com.ruoyi.web.controller.thunder;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.service.IThunderDataGovernanceService;
import com.ruoyi.system.domain.dto.ThunderGovernanceCleanRequest;
import com.ruoyi.system.domain.ThunderGovernanceRun;
import com.ruoyi.common.core.page.TableDataInfo;
import jakarta.validation.Valid;

/**
 * 数据治理管理接口：查看策略、只读预览并使用一次性令牌确认清理。
 */
@RestController
@RequestMapping("/thunder/governance")
public class ThunderDataGovernanceController extends BaseController
{
    @Autowired private IThunderDataGovernanceService governanceService;

    @PreAuthorize("@ss.hasPermi('thunder:governance:status')")
    @GetMapping("/status")
    public AjaxResult status() { return success(governanceService.status()); }

    /** 分页查询运行编号、冻结范围、实际删除量和失败原因。 */
    @PreAuthorize("@ss.hasPermi('thunder:governance:audit')")
    @GetMapping("/runs")
    public TableDataInfo runs(ThunderGovernanceRun filter)
    {
        startPage();
        return getDataTable(governanceService.selectRuns(filter));
    }

    /** 生成冻结删除范围的只读预览；令牌只允许当前管理员消费一次。 */
    @PreAuthorize("@ss.hasPermi('thunder:governance:preview')")
    @PostMapping("/preview")
    public AjaxResult preview() { return success(governanceService.preview(getUserId())); }

    /** 执行预览确认过的范围；不把一次性令牌写入通用操作日志。 */
    @PreAuthorize("@ss.hasPermi('thunder:governance:clean')")
    @Log(title = "雷暴数据清理", businessType = BusinessType.DELETE, isSaveRequestData = false)
    @PostMapping("/clean")
    public AjaxResult clean(@Valid @RequestBody ThunderGovernanceCleanRequest request)
    {
        return success(governanceService.clean(request, getUserId()));
    }
}
