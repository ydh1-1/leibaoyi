package com.ruoyi.system.service.validation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/** 验证历史查询日期的严格格式、顺序和最大范围。 */
class ThunderQueryTimeRangeTest
{
    private ThunderQueryTimeRange resolver;

    @BeforeEach
    void setUp()
    {
        resolver = new ThunderQueryTimeRange();
        ReflectionTestUtils.setField(resolver, "maxRangeDays", 366L);
    }

    @Test
    void resolvesInclusiveDayBoundaries()
    {
        String[] range = resolver.resolve("2026-08-01", "2026-08-05");
        assertEquals("2026-08-01 00:00:00", range[0]);
        assertEquals("2026-08-05 23:59:59", range[1]);
    }

    @Test
    void rejectsInvalidOrReversedDates()
    {
        assertThrows(IllegalArgumentException.class, () -> resolver.resolve("2026-02-30", "2026-03-01"));
        assertThrows(IllegalArgumentException.class, () -> resolver.resolve("2026-08-06", "2026-08-05"));
    }

    @Test
    void rejectsUnboundedRange()
    {
        assertThrows(IllegalArgumentException.class, () -> resolver.resolve("2025-01-01", "2026-08-05"));
    }
}
