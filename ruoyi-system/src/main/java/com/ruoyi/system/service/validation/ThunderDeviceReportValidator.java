package com.ruoyi.system.service.validation;

import java.time.Clock;
import java.util.Set;
import java.util.stream.Collectors;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import com.ruoyi.system.domain.dto.ThunderDeviceReportRequest;

/**
 * 设备报文的结构和跨字段语义校验器。
 * <p>Bean Validation 负责数值/长度边界，本类额外验证设备时间窗口和至少一个有效观测量。</p>
 */
@Component
public class ThunderDeviceReportValidator
{
    @Autowired private Validator validator;
    @Value("${thunder.ingest.max-past-seconds:3600}")
    private long maxPastSeconds;
    @Value("${thunder.ingest.max-future-seconds:60}")
    private long maxFutureSeconds;
    private final Clock clock = Clock.systemUTC();

    /** 校验失败时抛出不包含敏感内部信息的参数异常。 */
    public void validate(ThunderDeviceReportRequest request)
    {
        Set<ConstraintViolation<ThunderDeviceReportRequest>> violations = validator.validate(request);
        if (!violations.isEmpty())
        {
            String details = violations.stream()
                    .map(v -> v.getPropertyPath() + " " + v.getMessage())
                    .sorted().collect(Collectors.joining("; "));
            throw new IllegalArgumentException("设备报文参数不合法: " + details);
        }
        ThunderDeviceReportRequest.Observation observation = request.getObservation();
        if (observation.getElectricField() == null && observation.getNearestDistance() == null
                && observation.getStrikeCount1min() == null)
        {
            throw new IllegalArgumentException("观测至少需要一个有效测量量");
        }
        validateTime("observation.collectTime", observation.getCollectTime());
        for (int i = 0; i < request.getEvents().size(); i++)
        {
            validateTime("events[" + i + "].eventTime", request.getEvents().get(i).getEventTime());
        }
    }

    private void validateTime(String field, Long epochMillis)
    {
        long now = clock.millis();
        if (epochMillis == null || epochMillis < now - maxPastSeconds * 1000L
                || epochMillis > now + maxFutureSeconds * 1000L)
        {
            throw new IllegalArgumentException(field + " 超出允许时间窗口");
        }
    }
}
