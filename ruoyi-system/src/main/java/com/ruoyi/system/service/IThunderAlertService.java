package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.ThunderAlert;

public interface IThunderAlertService
{
    ThunderAlert selectById(Long alertId);
    List<ThunderAlert> selectList(ThunderAlert alert);
    int acknowledge(Long alertId, String username, String remark);
}
