package com.ruoyi.system.service.impl;

import java.util.Date;
import java.util.List;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.system.domain.ThunderDataBatch;
import com.ruoyi.system.domain.ThunderDevice;
import com.ruoyi.system.domain.ThunderDeviceReport;
import com.ruoyi.system.domain.ThunderLightningEvent;
import com.ruoyi.system.domain.ThunderObservation;
import com.ruoyi.system.domain.dto.ThunderDeviceReportRequest;
import com.ruoyi.system.domain.dto.ThunderDeviceReportResult;
import com.ruoyi.system.mapper.ThunderDeviceMapper;
import com.ruoyi.system.mapper.ThunderDeviceReportMapper;
import com.ruoyi.system.mapper.ThunderLightningEventMapper;
import com.ruoyi.system.mapper.ThunderObservationMapper;
import com.ruoyi.system.service.IThunderDataIngestService;
import com.ruoyi.system.exception.ThunderReportConflictException;

/**
 * 统一数据接入实现。
 * <p>无论是模拟器还是真实设备上报，最终都走这条落库+告警链路，
 * 保证业务判定逻辑单一、一致。</p>
 */
@Service
public class ThunderDataIngestServiceImpl implements IThunderDataIngestService
{
    private static final Logger log = LoggerFactory.getLogger(ThunderDataIngestServiceImpl.class);

    @Autowired private ThunderObservationMapper observationMapper;
    @Autowired private ThunderLightningEventMapper eventMapper;
    @Autowired private ThunderDeviceMapper deviceMapper;
    @Autowired private ThunderDeviceReportMapper reportMapper;
    @Autowired private ThunderAlertEvaluator alertEvaluator;

    @Override
    @Transactional
    public int ingest(ThunderDataBatch batch)
    {
        if (batch == null || batch.isEmpty()) return 0;
        // 先入库所有雷击事件，确保后续告警判定能统计到本批事件
        for (ThunderLightningEvent event : batch.getEvents())
        {
            if (event.getEventId() == null)
            {
                eventMapper.insertThunderLightningEvent(event);
            }
        }
        int count = 0;
        for (ThunderObservation observation : batch.getObservations())
        {
            ThunderObservation previous = observation.getDeviceId() == null ? null
                    : observationMapper.selectLatestByDevice(observation.getDeviceId());
            observationMapper.insertThunderObservation(observation);
            count++;
            ThunderDevice device = observation.getDeviceId() == null ? null
                    : deviceMapper.selectThunderDeviceById(observation.getDeviceId());
            if (device != null)
            {
                alertEvaluator.evaluateWeather(device, observation, null, previous);
            }
        }
        return count;
    }

    /**
     * 真实设备报文的事务边界：幂等台账、事件、观测、心跳和告警必须共同提交或共同回滚。
     */
    @Override
    @Transactional
    public ThunderDeviceReportResult ingestDeviceReport(ThunderDevice device,
            ThunderDeviceReportRequest request, String requestHash)
    {
        ThunderDevice lockedDevice = deviceMapper.selectThunderDeviceByIdForUpdate(device.getDeviceId());
        if (lockedDevice == null || !"0".equals(lockedDevice.getStatus()))
        {
            throw new ThunderReportConflictException("设备不存在或已停用");
        }
        ThunderDeviceReport existing = reportMapper.selectByDeviceMessage(device.getDeviceId(), request.getMessageId());
        if (existing != null)
        {
            if (!requestHash.equals(existing.getRequestHash()))
            {
                throw new ThunderReportConflictException("同一 messageId 的报文内容不一致");
            }
            if (!"SUCCEEDED".equals(existing.getProcessStatus()))
            {
                throw new ThunderReportConflictException("设备报文正在处理或需要运维复核");
            }
            return result(existing, true);
        }
        Long maxSequence = reportMapper.selectMaxSequence(device.getDeviceId());
        if (maxSequence != null && request.getSequence() <= maxSequence)
        {
            throw new ThunderReportConflictException("新报文 sequence 必须严格递增");
        }

        ThunderDeviceReport report = new ThunderDeviceReport();
        report.setDeviceId(device.getDeviceId());
        report.setMessageId(request.getMessageId());
        report.setSourceSequence(request.getSequence());
        report.setRequestHash(requestHash);
        if (reportMapper.insertProcessing(report) == 0)
        {
            ThunderDeviceReport concurrent = reportMapper.selectByDeviceMessage(device.getDeviceId(), request.getMessageId());
            if (concurrent == null || !requestHash.equals(concurrent.getRequestHash()))
            {
                throw new ThunderReportConflictException("messageId 或 sequence 与已有报文冲突");
            }
            if (!"SUCCEEDED".equals(concurrent.getProcessStatus()))
            {
                throw new ThunderReportConflictException("设备报文正在处理或需要运维复核");
            }
            return result(concurrent, true);
        }

        int insertedEvents = 0;
        ThunderLightningEvent representativeEvent = null;
        for (ThunderDeviceReportRequest.Event source : request.getEvents())
        {
            ThunderLightningEvent event = toEvent(lockedDevice, request.getMessageId(), source);
            int inserted = eventMapper.insertThunderLightningEvent(event);
            insertedEvents += inserted;
            if (inserted > 0 && (representativeEvent == null
                    || event.getEventTime().after(representativeEvent.getEventTime())))
            {
                representativeEvent = event;
            }
        }

        ThunderObservation observation = toObservation(lockedDevice, request);
        ThunderObservation previous = observationMapper.selectLatestByDevice(lockedDevice.getDeviceId());
        observationMapper.insertThunderObservation(observation);
        alertEvaluator.evaluateWeather(lockedDevice, observation, representativeEvent, previous);
        deviceMapper.updateHeartbeat(lockedDevice.getDeviceId());

        report.setObservationId(observation.getObservationId());
        report.setEventCount(insertedEvents);
        reportMapper.markSucceeded(report);
        return result(report, false);
    }

    private ThunderObservation toObservation(ThunderDevice device, ThunderDeviceReportRequest request)
    {
        ThunderDeviceReportRequest.Observation source = request.getObservation();
        ThunderObservation observation = new ThunderObservation();
        observation.setStationId(device.getStationId());
        observation.setDeviceId(device.getDeviceId());
        observation.setElectricField(source.getElectricField());
        observation.setStrikeCount1min(source.getStrikeCount1min());
        observation.setNearestDistance(source.getNearestDistance());
        observation.setSimulationState("REAL");
        observation.setSourceMessageId(request.getMessageId());
        observation.setQualityLevel(source.getQualityLevel());
        observation.setCollectTime(new Date(source.getCollectTime()));
        return observation;
    }

    private ThunderLightningEvent toEvent(ThunderDevice device, String messageId,
            ThunderDeviceReportRequest.Event source)
    {
        ThunderLightningEvent event = new ThunderLightningEvent();
        event.setEventCode(stableEventCode(device.getDeviceId(), source.getSourceEventId()));
        event.setSourceEventId(source.getSourceEventId());
        event.setSourceMessageId(messageId);
        event.setStationId(device.getStationId());
        event.setDeviceId(device.getDeviceId());
        event.setEventTime(new Date(source.getEventTime()));
        event.setDistanceKm(source.getDistanceKm());
        event.setDistanceRange(distanceRange(source.getDistanceKm()));
        event.setDirection(source.getDirection());
        event.setLightningType(source.getLightningType());
        event.setPolarity(source.getPolarity());
        event.setAmplitude(source.getAmplitude());
        event.setStrikeLatitude(source.getStrikeLatitude());
        event.setStrikeLongitude(source.getStrikeLongitude());
        event.setQualityLevel(source.getQualityLevel());
        return event;
    }

    private static ThunderDeviceReportResult result(ThunderDeviceReport report, boolean duplicate)
    {
        ThunderDeviceReportResult result = new ThunderDeviceReportResult();
        result.setMessageId(report.getMessageId());
        result.setObservationId(report.getObservationId());
        result.setEventCount(report.getEventCount() == null ? 0 : report.getEventCount());
        result.setDuplicate(duplicate);
        return result;
    }

    private static String stableEventCode(Long deviceId, String sourceEventId)
    {
        try
        {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest((deviceId + ":" + sourceEventId).getBytes(StandardCharsets.UTF_8));
            StringBuilder value = new StringBuilder("DEV");
            for (int i = 0; i < 20; i++) value.append(String.format("%02x", digest[i]));
            return value.toString();
        }
        catch (Exception exception)
        {
            throw new IllegalStateException("SHA-256 不可用", exception);
        }
    }

    private static String distanceRange(java.math.BigDecimal distance)
    {
        if (distance == null) return null;
        if (distance.compareTo(java.math.BigDecimal.valueOf(5)) <= 0) return "RANGE_0_5";
        if (distance.compareTo(java.math.BigDecimal.valueOf(10)) <= 0) return "RANGE_5_10";
        if (distance.compareTo(java.math.BigDecimal.valueOf(20)) <= 0) return "RANGE_10_20";
        if (distance.compareTo(java.math.BigDecimal.valueOf(30)) <= 0) return "RANGE_20_30";
        return "RANGE_OVER_30";
    }
}
