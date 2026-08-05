package com.ruoyi.system.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.system.domain.ThunderAlert;
import com.ruoyi.system.mapper.ThunderAlertMapper;
import com.ruoyi.system.service.IThunderAlertService;
import com.ruoyi.system.service.IThunderAlertOutboxService;
import com.ruoyi.system.event.ThunderAlertEvent;
import java.util.Date;

/** 告警查询与人工确认服务。 */
@Service
public class ThunderAlertServiceImpl implements IThunderAlertService
{
    @Autowired
    private ThunderAlertMapper mapper;
    @Autowired
    private IThunderAlertOutboxService outboxService;
    @Override public ThunderAlert selectById(Long alertId) { return mapper.selectThunderAlertById(alertId); }
    @Override public List<ThunderAlert> selectList(ThunderAlert alert) { return mapper.selectThunderAlertList(alert); }

    @Override
    @Transactional
    public int acknowledge(Long alertId, String username, String remark)
    {
        ThunderAlert alert = mapper.selectThunderAlertById(alertId);
        if (alert == null || !"ACTIVE".equals(alert.getAlertStatus())) return 0;
        alert.setAcknowledgeUser(username);
        alert.setHandleRemark(remark);
        int rows = mapper.acknowledgeThunderAlert(alert);
        if (rows > 0)
        {
            alert.setAlertStatus("ACKNOWLEDGED");
            alert.setAcknowledgeTime(new Date());
            alert.setLockVersion(alert.getLockVersion() + 1);
            outboxService.enqueue(ThunderAlertEvent.Action.ACKNOWLEDGE, alert);
        }
        return rows;
    }
}
