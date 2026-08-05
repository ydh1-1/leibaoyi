package com.ruoyi.system.service.validation;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** 历史查询共用的严格日期范围解析器，防止无界扫描和模糊日期被数据库隐式转换。 */
@Component
public class ThunderQueryTimeRange
{
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE;
    @Value("${thunder.query.max-range-days:366}") private long maxRangeDays;
    private final Clock clock = Clock.systemDefaultZone();

    /**
     * 解析 yyyy-MM-dd 范围；空值默认最近 30 天。
     * @return 两个可直接绑定 SQL 参数的日始、日末时间字符串
     */
    public String[] resolve(String beginTime, String endTime)
    {
        try
        {
            LocalDate end = isBlank(endTime) ? LocalDate.now(clock) : LocalDate.parse(endTime, FORMATTER);
            LocalDate begin = isBlank(beginTime) ? end.minusDays(29) : LocalDate.parse(beginTime, FORMATTER);
            long days = ChronoUnit.DAYS.between(begin, end) + 1;
            if (days < 1) throw new IllegalArgumentException("开始日期不能晚于结束日期");
            if (days > maxRangeDays) throw new IllegalArgumentException("查询日期范围不能超过 " + maxRangeDays + " 天");
            return new String[] { begin + " 00:00:00", end + " 23:59:59" };
        }
        catch (DateTimeParseException exception)
        {
            throw new IllegalArgumentException("日期必须使用 yyyy-MM-dd 格式");
        }
    }

    private boolean isBlank(String value) { return value == null || value.isBlank(); }
}
