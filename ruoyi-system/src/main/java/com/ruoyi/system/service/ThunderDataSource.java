package com.ruoyi.system.service;

import com.ruoyi.system.domain.ThunderDataBatch;
import com.ruoyi.system.domain.ThunderDataSourceType;

/**
 * 雷暴数据源抽象。
 * <p>业务层只依赖该接口，不关心数据来自模拟器还是真实设备。
 * 当前已有 {@code ThunderSimulationServiceImpl} 实现；将来接真实设备时，
 * 新增 HTTP/MQTT/Modbus 实现即可，业务层与存储层无需改动。</p>
 */
public interface ThunderDataSource
{
    /** 数据源类型，用于配置选择当前生效的数据源 */
    ThunderDataSourceType getType();

    /** 数据源是否启用（配置开关） */
    boolean isEnabled();

    /** 拉取一批观测与雷击事件数据 */
    ThunderDataBatch pull();

    /** 数据源运行状态描述（用于监控页展示） */
    java.util.Map<String, Object> status();
}
