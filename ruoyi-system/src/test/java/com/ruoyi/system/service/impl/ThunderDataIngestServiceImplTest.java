package com.ruoyi.system.service.impl;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.test.util.ReflectionTestUtils;
import com.ruoyi.system.domain.ThunderDataBatch;
import com.ruoyi.system.domain.ThunderDevice;
import com.ruoyi.system.domain.ThunderDeviceReport;
import com.ruoyi.system.domain.ThunderObservation;
import com.ruoyi.system.domain.dto.ThunderDeviceReportRequest;
import com.ruoyi.system.exception.ThunderReportConflictException;
import com.ruoyi.system.mapper.ThunderDeviceMapper;
import com.ruoyi.system.mapper.ThunderDeviceReportMapper;
import com.ruoyi.system.mapper.ThunderLightningEventMapper;
import com.ruoyi.system.mapper.ThunderObservationMapper;

/** 验证真实设备事务入口的幂等回执和严格序号门禁。 */
class ThunderDataIngestServiceImplTest
{
    private ThunderDataIngestServiceImpl service;
    private ThunderDeviceMapper deviceMapper;
    private ThunderDeviceReportMapper reportMapper;
    private ThunderObservationMapper observationMapper;
    private ThunderLightningEventMapper eventMapper;
    private ThunderAlertEvaluator alertEvaluator;
    private ThunderDevice device;

    @BeforeEach
    void setUp()
    {
        service = new ThunderDataIngestServiceImpl();
        deviceMapper = org.mockito.Mockito.mock(ThunderDeviceMapper.class);
        reportMapper = org.mockito.Mockito.mock(ThunderDeviceReportMapper.class);
        observationMapper = org.mockito.Mockito.mock(ThunderObservationMapper.class);
        eventMapper = org.mockito.Mockito.mock(ThunderLightningEventMapper.class);
        alertEvaluator = org.mockito.Mockito.mock(ThunderAlertEvaluator.class);
        ReflectionTestUtils.setField(service, "deviceMapper", deviceMapper);
        ReflectionTestUtils.setField(service, "reportMapper", reportMapper);
        ReflectionTestUtils.setField(service, "observationMapper", observationMapper);
        ReflectionTestUtils.setField(service, "eventMapper", eventMapper);
        ReflectionTestUtils.setField(service, "alertEvaluator", alertEvaluator);
        device = new ThunderDevice();
        device.setDeviceId(5L);
        device.setDeviceCode("DEVICE-005");
        device.setStatus("0");
        when(deviceMapper.selectThunderDeviceByIdForUpdate(5L)).thenReturn(device);
    }

    @Test
    void returnsSucceededDuplicateWithoutWritingAgain()
    {
        ThunderDeviceReport existing = new ThunderDeviceReport();
        existing.setMessageId("msg-1");
        existing.setRequestHash("hash");
        existing.setProcessStatus("SUCCEEDED");
        when(reportMapper.selectByDeviceMessage(5L, "msg-1")).thenReturn(existing);

        assertTrue(service.ingestDeviceReport(device, request("msg-1", 10L), "hash").isDuplicate());
        verify(reportMapper, never()).insertProcessing(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsSequenceThatDoesNotIncrease()
    {
        when(reportMapper.selectMaxSequence(5L)).thenReturn(10L);
        ThunderDeviceReportRequest request = request("msg-2", 10L);
        assertThrows(ThunderReportConflictException.class,
                () -> service.ingestDeviceReport(device, request, "hash-2"));
        verify(reportMapper, never()).insertProcessing(org.mockito.ArgumentMatchers.any());
    }

    /** 保证变化率评估使用数据库中的上一样本，而不是刚写入的当前样本或进程内缓存。 */
    @Test
    void readsPreviousObservationBeforeInsertAndEvaluation()
    {
        ThunderObservation previous = new ThunderObservation();
        previous.setDeviceId(5L);
        ThunderObservation current = new ThunderObservation();
        current.setDeviceId(5L);
        when(observationMapper.selectLatestByDevice(5L)).thenReturn(previous);
        when(deviceMapper.selectThunderDeviceById(5L)).thenReturn(device);

        service.ingest(new ThunderDataBatch(List.of(current), Collections.emptyList()));

        InOrder order = inOrder(observationMapper, alertEvaluator);
        order.verify(observationMapper).selectLatestByDevice(5L);
        order.verify(observationMapper).insertThunderObservation(current);
        order.verify(alertEvaluator).evaluateWeather(device, current, null, previous);
    }

    private ThunderDeviceReportRequest request(String messageId, Long sequence)
    {
        ThunderDeviceReportRequest request = new ThunderDeviceReportRequest();
        request.setDeviceCode(device.getDeviceCode());
        request.setMessageId(messageId);
        request.setSequence(sequence);
        return request;
    }
}
