package com.ruoyi.web.controller.thunder;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.system.service.IThunderMonitorService;
import com.ruoyi.web.websocket.thunder.ThunderWebSocketTicketService;

@RestController
@RequestMapping("/thunder/monitor")
public class ThunderMonitorController extends BaseController
{
    @Autowired private IThunderMonitorService service;
    @Autowired private ThunderWebSocketTicketService ticketService;

    @PreAuthorize("@ss.hasPermi('thunder:monitor:view')")
    @PostMapping("/socket-ticket")
    public AjaxResult socketTicket()
    {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("ticket", ticketService.issue(getUserId()));
        result.put("expiresInSeconds", ThunderWebSocketTicketService.TICKET_TTL_SECONDS);
        return success(result);
    }

    @PreAuthorize("@ss.hasPermi('thunder:monitor:view')")
    @GetMapping("/overview")
    public AjaxResult overview() { return success(service.overview()); }

    @PreAuthorize("@ss.hasPermi('thunder:monitor:view')")
    @GetMapping("/events")
    public AjaxResult events(@RequestParam(required = false) Long stationId,
            @RequestParam(required = false, defaultValue = "30") Integer minutes)
    {
        return success(service.events(stationId, minutes));
    }

    @PreAuthorize("@ss.hasPermi('thunder:monitor:view')")
    @GetMapping("/trend")
    public AjaxResult trend(@RequestParam Long deviceId,
            @RequestParam(required = false, defaultValue = "30") Integer minutes)
    {
        return success(service.trend(deviceId, minutes));
    }

    @PreAuthorize("@ss.hasPermi('thunder:monitor:view')")
    @GetMapping("/all-clear/{stationId}")
    public AjaxResult allClear(@PathVariable Long stationId) { return success(service.allClear(stationId)); }
}
