package com.ruoyi.system.service.validation;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import java.math.BigDecimal;
import java.util.ArrayList;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import com.ruoyi.system.domain.dto.ThunderDeviceReportRequest;

/** 验证设备报文的结构边界和跨字段时间语义。 */
class ThunderDeviceReportValidatorTest
{
    private ThunderDeviceReportValidator reportValidator;

    @BeforeEach
    void setUp()
    {
        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
        reportValidator = new ThunderDeviceReportValidator();
        ReflectionTestUtils.setField(reportValidator, "validator", validator);
        ReflectionTestUtils.setField(reportValidator, "maxPastSeconds", 3600L);
        ReflectionTestUtils.setField(reportValidator, "maxFutureSeconds", 60L);
    }

    /** 合法、近期且至少包含一个测量量的报文应通过。 */
    @Test
    void acceptsValidReport()
    {
        assertDoesNotThrow(() -> reportValidator.validate(validRequest()));
    }

    /** messageId 只允许稳定的标识符字符，避免日志和唯一键污染。 */
    @Test
    void rejectsUnsafeMessageId()
    {
        ThunderDeviceReportRequest request = validRequest();
        request.setMessageId("bad message/id");
        assertThrows(IllegalArgumentException.class, () -> reportValidator.validate(request));
    }

    /** 即使结构合法，超过接入时钟窗口的历史观测也必须拒绝。 */
    @Test
    void rejectsStaleObservation()
    {
        ThunderDeviceReportRequest request = validRequest();
        request.getObservation().setCollectTime(System.currentTimeMillis() - 3_601_000L);
        assertThrows(IllegalArgumentException.class, () -> reportValidator.validate(request));
    }

    /** 没有电场、距离和雷击计数的空观测没有业务意义。 */
    @Test
    void rejectsObservationWithoutMeasurements()
    {
        ThunderDeviceReportRequest request = validRequest();
        request.getObservation().setElectricField(null);
        assertThrows(IllegalArgumentException.class, () -> reportValidator.validate(request));
    }

    private ThunderDeviceReportRequest validRequest()
    {
        ThunderDeviceReportRequest request = new ThunderDeviceReportRequest();
        request.setDeviceCode("THUNDER-001");
        request.setMessageId("msg-0001");
        request.setSequence(1L);
        request.setEvents(new ArrayList<>());
        ThunderDeviceReportRequest.Observation observation = new ThunderDeviceReportRequest.Observation();
        observation.setCollectTime(System.currentTimeMillis());
        observation.setElectricField(new BigDecimal("123.45"));
        observation.setQualityLevel("A");
        request.setObservation(observation);
        return request;
    }
}
