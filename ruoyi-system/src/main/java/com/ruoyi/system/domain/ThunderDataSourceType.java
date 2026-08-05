package com.ruoyi.system.domain;

/**
 * 雷暴数据来源类型。
 * <p>系统支持多种数据源接入（模拟器、HTTP 上报、MQTT、Modbus 等），
 * 业务层（告警判定、统计、监控）与数据来源解耦，仅依赖 {@link ThunderDataSource} 抽象。</p>
 */
public enum ThunderDataSourceType
{
    /** 模拟数据源（演示/开发阶段） */
    SIMULATION("SIMULATION", "模拟"),
    /** 真实设备通过 HTTP 上报 */
    HTTP_REPORT("HTTP_REPORT", "设备上报"),
    /** MQTT 订阅（预留） */
    MQTT("MQTT", "MQTT"),
    /** Modbus 轮询（预留） */
    MODBUS("MODBUS", "Modbus"),
    /** TCP 长连接（预留） */
    TCP("TCP", "TCP");

    private final String code;
    private final String desc;

    ThunderDataSourceType(String code, String desc)
    {
        this.code = code;
        this.desc = desc;
    }

    public String getCode() { return code; }
    public String getDesc() { return desc; }
}
