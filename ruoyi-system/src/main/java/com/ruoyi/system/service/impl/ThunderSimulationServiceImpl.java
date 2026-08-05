package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.context.annotation.Profile;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.system.domain.ThunderDataBatch;
import com.ruoyi.system.domain.ThunderDataSourceType;
import com.ruoyi.system.domain.ThunderDevice;
import com.ruoyi.system.domain.ThunderLightningEvent;
import com.ruoyi.system.domain.ThunderObservation;
import com.ruoyi.system.domain.ThunderStation;
import com.ruoyi.system.mapper.ThunderDeviceMapper;
import com.ruoyi.system.mapper.ThunderLightningEventMapper;
import com.ruoyi.system.mapper.ThunderStationMapper;
import com.ruoyi.system.service.IThunderDataIngestService;
import com.ruoyi.system.service.IThunderSimulationService;
import com.ruoyi.system.service.ThunderDataSource;

/**
 * 有状态雷暴过程模拟器（作为 {@link ThunderDataSource} 的一个实现）。
 * <p>所有生成数据均为演示数据。真实设备接入后，可将当前生效数据源切换为 HTTP/MQTT/Modbus 实现。</p>
 */
@Service
@Profile("!prod & (dev | simulation)")
public class ThunderSimulationServiceImpl implements IThunderSimulationService, ThunderDataSource
{
    private static final Logger log = LoggerFactory.getLogger(ThunderSimulationServiceImpl.class);
    private static final AtomicLong CODE_SEQUENCE = new AtomicLong();
    private final Map<Long, DeviceSimulation> states = new ConcurrentHashMap<>();

    @Value("${thunder.simulation.enabled:false}")
    private boolean enabled;
    @Value("${thunder.simulation.auto-cycle:true}")
    private boolean autoCycle;
    private volatile boolean running = true;

    @Autowired private ThunderStationMapper stationMapper;
    @Autowired private ThunderDeviceMapper deviceMapper;
    @Autowired private ThunderLightningEventMapper eventMapper;
    @Autowired private IThunderDataIngestService ingestService;
    @Autowired private ThunderAlertEvaluator alertEvaluator;

    // ==================== ThunderDataSource 接口 ====================

    @Override
    public ThunderDataSourceType getType() { return ThunderDataSourceType.SIMULATION; }

    @Override
    public boolean isEnabled() { return enabled; }

    @Override
    public ThunderDataBatch pull()
    {
        if (!running)
        {
            return ThunderDataBatch.empty();
        }
        List<ThunderDevice> devices = deviceMapper.selectSimulationDevices();
        ThunderDataBatch batch = new ThunderDataBatch(
                new java.util.ArrayList<>(), new java.util.ArrayList<>());
        for (ThunderDevice device : devices)
        {
            ThunderStation station = stationMapper.selectThunderStationById(device.getStationId());
            if (station == null) continue;
            DeviceSimulation state = states.computeIfAbsent(device.getDeviceId(),
                    key -> DeviceSimulation.clear(ThreadLocalRandom.current().nextDouble(0, 360)));
            advance(state);
            generateSample(device, station, state, batch);
            deviceMapper.updateHeartbeat(device.getDeviceId());
        }
        return batch;
    }

    @Override
    public Map<String, Object> status()
    {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("type", getType().getCode());
        result.put("enabled", enabled);
        result.put("running", running);
        result.put("autoCycle", autoCycle);
        result.put("deviceStateCount", states.size());
        result.put("simulation", true);
        result.put("disclaimer", "当前为模拟数据，不作为实际安全决策依据");
        return result;
    }

    // ==================== 定时调度：模拟数据源作为当前数据源时自动拉取并落库 ====================

    @Scheduled(fixedDelayString = "${thunder.simulation.interval:2000}")
    @Transactional
    public void scheduledTick()
    {
        if (!enabled) return;
        try
        {
            ThunderDataBatch batch = pull();
            if (!batch.isEmpty())
            {
                ingestService.ingest(batch);
            }
        }
        catch (Exception ex)
        {
            log.error("雷暴模拟任务执行失败，本轮已跳过", ex);
        }
    }

    private void advance(DeviceSimulation state)
    {
        state.step++;
        ThreadLocalRandom random = ThreadLocalRandom.current();
        state.direction = normalizeDirection(state.direction + random.nextDouble(-1.5, 1.5));
        switch (state.phase)
        {
            case "CLEAR":
                state.distance = clamp(state.distance + random.nextDouble(-0.35, 0.35), 35, 50);
                state.electricField = approach(state.electricField, random.nextDouble(-600, 600), 0.3);
                if (autoCycle && state.step >= 90) state.enter("APPROACHING", 42);
                break;
            case "APPROACHING":
                state.distance = clamp(state.distance - random.nextDouble(0.35, 0.8), 8, 45);
                state.electricField = approach(state.electricField,
                        Math.copySign(2500 + (45 - state.distance) * 150, state.fieldSign), 0.3);
                if (state.step >= 55 || state.distance <= 10) state.enter("ACTIVE", Math.min(10, state.distance));
                break;
            case "ACTIVE":
                state.distance = clamp(state.distance + random.nextDouble(-0.55, 0.55), 2, 15);
                state.electricField = Math.copySign(random.nextDouble(6200, 11000), state.fieldSign);
                if (state.step >= 60) state.enter("LEAVING", Math.max(8, state.distance));
                break;
            case "LEAVING":
                state.distance = clamp(state.distance + random.nextDouble(0.45, 0.9), 8, 50);
                state.electricField = approach(state.electricField, Math.copySign(500, state.fieldSign), 0.28);
                if (state.step >= 55 || state.distance >= 45) state.enter("CLEAR", 45);
                break;
            default:
                state.enter("CLEAR", 45);
        }
    }

    private void generateSample(ThunderDevice device, ThunderStation station, DeviceSimulation state,
            ThunderDataBatch batch)
    {
        Date now = new Date();
        boolean hasLightning = !"ELECTRIC_FIELD_MILL".equals(device.getDeviceType());
        boolean hasElectricField = !"LIGHTNING_DETECTOR".equals(device.getDeviceType());
        ThunderLightningEvent event = null;
        if (hasLightning && ThreadLocalRandom.current().nextDouble() < lightningProbability(state))
        {
            event = buildEvent(device, station, state, now);
            // 先入库雷击事件，保证 countRecentEvents 统计到本次事件（与原始行为一致）
            eventMapper.insertThunderLightningEvent(event);
        }
        int strikes = eventMapper.countRecentEvents(
                station.getStationId(), device.getDeviceId(), 60, true, now);
        ThunderObservation observation = new ThunderObservation();
        observation.setStationId(station.getStationId());
        observation.setDeviceId(device.getDeviceId());
        observation.setElectricField(hasElectricField ? decimal(state.electricField) : null);
        observation.setStrikeCount1min(strikes);
        observation.setNearestDistance(hasLightning ? decimal(state.distance) : null);
        observation.setThunderLevel(levelForDistance(state.distance));
        observation.setSimulationState(state.phase);
        observation.setCollectTime(now);
        batch.getObservations().add(observation);
    }

    private ThunderLightningEvent buildEvent(ThunderDevice device, ThunderStation station,
            DeviceSimulation state, Date now)
    {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        double centerRadians = Math.toRadians(state.direction);
        double centerNorthKm = state.distance * Math.cos(centerRadians);
        double centerEastKm = state.distance * Math.sin(centerRadians);
        double clusterRadiusKm = "ACTIVE".equals(state.phase) ? 4.5
                : "APPROACHING".equals(state.phase) ? 3.0 : 4.0;
        double offsetDistanceKm = clusterRadiusKm * random.nextDouble() * random.nextDouble();
        double offsetRadians = random.nextDouble(0, Math.PI * 2);
        double northKm = centerNorthKm + offsetDistanceKm * Math.cos(offsetRadians);
        double eastKm = centerEastKm + offsetDistanceKm * Math.sin(offsetRadians);
        double distance = clamp(Math.sqrt(northKm * northKm + eastKm * eastKm), 0.5, 55);
        double direction = normalizeDirection(Math.toDegrees(Math.atan2(eastKm, northKm)));
        double latitude = station.getLatitude().doubleValue() + northKm / 111.0;
        double longitudeScale = Math.max(0.2, Math.cos(Math.toRadians(station.getLatitude().doubleValue())));
        double longitude = station.getLongitude().doubleValue() + eastKm / (111.0 * longitudeScale);
        ThunderLightningEvent event = new ThunderLightningEvent();
        event.setEventCode(code("EVT"));
        event.setStationId(station.getStationId());
        event.setDeviceId(device.getDeviceId());
        event.setEventTime(now);
        event.setDistanceKm(decimal(distance));
        event.setDistanceRange(distanceRange(distance));
        event.setDirection(decimal(direction));
        event.setLightningType(random.nextDouble() < 0.72 ? "CLOUD_TO_GROUND" : "INTRA_CLOUD");
        event.setPolarity(random.nextBoolean() ? "POSITIVE" : "NEGATIVE");
        event.setAmplitude(decimal(random.nextDouble(8, 120)));
        event.setStrikeLatitude(decimal6(latitude));
        event.setStrikeLongitude(decimal6(longitude));
        event.setQualityLevel(distance <= 20 ? "A" : distance <= 35 ? "B" : "C");
        return event;
    }

    private double lightningProbability(DeviceSimulation state)
    {
        switch (state.phase)
        {
            case "APPROACHING": return clamp(0.02 + state.step * 0.0025, 0.02, 0.12);
            case "ACTIVE": return 0.22;
            case "LEAVING": return clamp(0.10 - state.step * 0.0017, 0.01, 0.10);
            default: return 0.0;
        }
    }

    @Override
    public Map<String, Object> start()
    {
        ThunderDevice filter = new ThunderDevice();
        filter.setStatus("0");
        for (ThunderDevice device : deviceMapper.selectThunderDeviceList(filter))
        {
            deviceMapper.updateOnlineState(device.getDeviceId(), "1", "NORMAL");
        }
        running = true;
        alertEvaluator.clearRecoveredDeviceAlerts();
        return status();
    }
    @Override public Map<String, Object> pause() { running = false; return status(); }

    @Override
    public Map<String, Object> reset()
    {
        states.clear();
        running = enabled;
        return status();
    }

    @Override
    public Map<String, Object> forceDanger()
    {
        for (ThunderDevice device : deviceMapper.selectSimulationDevices())
        {
            DeviceSimulation state = states.computeIfAbsent(device.getDeviceId(), key -> DeviceSimulation.clear(180));
            state.enter("ACTIVE", ThreadLocalRandom.current().nextDouble(2, 4.5));
            state.electricField = Math.copySign(9500, state.fieldSign);
        }
        running = true;
        return status();
    }

    private static String code(String prefix)
    {
        return prefix + new SimpleDateFormat("yyyyMMddHHmmssSSS").format(new Date())
                + String.format("%03d", CODE_SEQUENCE.incrementAndGet() % 1000);
    }
    private static BigDecimal decimal(double value) { return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP); }
    private static BigDecimal decimal6(double value) { return BigDecimal.valueOf(value).setScale(6, RoundingMode.HALF_UP); }
    private static double approach(double current, double target, double rate) { return current + (target - current) * rate; }
    private static double clamp(double value, double min, double max) { return Math.max(min, Math.min(max, value)); }
    private static double normalizeDirection(double value) { return (value % 360 + 360) % 360; }
    private static int levelForDistance(double distance) { return distance <= 5 ? 4 : distance <= 10 ? 3 : distance <= 20 ? 2 : distance <= 30 ? 1 : 0; }
    private static String distanceRange(double distance)
    {
        if (distance <= 5) return "RANGE_0_5";
        if (distance <= 10) return "RANGE_5_10";
        if (distance <= 20) return "RANGE_10_20";
        if (distance <= 30) return "RANGE_20_30";
        return "RANGE_OVER_30";
    }

    private static final class DeviceSimulation
    {
        private String phase;
        private int step;
        private double distance;
        private double direction;
        private double electricField;
        private double fieldSign;

        private static DeviceSimulation clear(double direction)
        {
            DeviceSimulation state = new DeviceSimulation();
            state.phase = "CLEAR";
            state.distance = 45;
            state.direction = direction;
            state.electricField = 300;
            state.fieldSign = ThreadLocalRandom.current().nextBoolean() ? 1 : -1;
            return state;
        }

        private void enter(String newPhase, double newDistance)
        {
            phase = newPhase;
            step = 0;
            distance = newDistance;
            if ("CLEAR".equals(newPhase)) fieldSign = ThreadLocalRandom.current().nextBoolean() ? 1 : -1;
        }
    }
}
