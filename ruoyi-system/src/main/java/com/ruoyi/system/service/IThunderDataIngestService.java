package com.ruoyi.system.service;

import com.ruoyi.system.domain.ThunderDataBatch;
import com.ruoyi.system.domain.ThunderDevice;
import com.ruoyi.system.domain.dto.ThunderDeviceReportRequest;
import com.ruoyi.system.domain.dto.ThunderDeviceReportResult;

/**
 * 雷暴数据接入服务：接收数据源批次，统一落库并触发告警判定。
 */
public interface IThunderDataIngestService
{
    /**
     * 处理一批来自数据源的原始数据。
     * <p>内部会：插入观测/事件 → 更新设备心跳 → 评估天气与设备告警。
     * 事务由调用方（定时任务或 HTTP 接收接口）控制。</p>
     *
     * @return 实际写入的观测数
     */
    int ingest(ThunderDataBatch batch);

    /**
     * 在一个事务中处理经过认证和校验的真实设备完整报文。
     * @param device 已通过设备凭据绑定得到的可信设备，不能使用请求体自行构造
     * @param request 强类型设备载荷
     * @param requestHash 原始请求体 SHA-256，用于审计同一 messageId 的内容一致性
     * @return 幂等处理回执
     */
    ThunderDeviceReportResult ingestDeviceReport(ThunderDevice device,
            ThunderDeviceReportRequest request, String requestHash);

}
