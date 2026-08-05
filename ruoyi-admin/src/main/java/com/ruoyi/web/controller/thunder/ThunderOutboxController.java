package com.ruoyi.web.controller.thunder;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.domain.ThunderAlertOutbox;
import com.ruoyi.system.service.IThunderAlertOutboxService;

/** 告警可靠投递的运维查询与受控死信重试接口。 */
@RestController
@RequestMapping("/thunder/outbox")
public class ThunderOutboxController extends BaseController
{
    @Autowired private IThunderAlertOutboxService outboxService;

    @PreAuthorize("@ss.hasPermi('thunder:outbox:list')")
    @GetMapping("/list")
    public TableDataInfo list(ThunderAlertOutbox filter)
    {
        startPage();
        List<ThunderAlertOutbox> list = outboxService.selectList(filter);
        return getDataTable(list);
    }

    /** 人工重试只改变 DEAD 投递记录，不修改告警和业务数据。 */
    @PreAuthorize("@ss.hasPermi('thunder:outbox:retry')")
    @Log(title = "雷暴告警死信重试", businessType = BusinessType.UPDATE)
    @PostMapping("/{outboxId}/retry")
    public AjaxResult retry(@PathVariable Long outboxId)
    {
        return outboxService.retryDead(outboxId) > 0 ? success("已进入重试队列") : error("仅 DEAD 记录可以重试");
    }
}
