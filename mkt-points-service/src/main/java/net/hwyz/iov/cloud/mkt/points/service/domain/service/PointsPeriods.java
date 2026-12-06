package net.hwyz.iov.cloud.mkt.points.service.domain.service;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.TemporalAdjusters;

/**
 * 周期统计窗口（D-004：日/周/月上限，UTC 边界）。
 *
 * @author hwyz_leo
 */
public final class PointsPeriods {

    private PointsPeriods() {
    }

    /**
     * 计算当前时刻所在日/周/月的统计窗口。
     *
     * @param now 服务端当前时间
     * @return 窗口（起始含，结束不含）
     */
    public static Windows of(Instant now) {
        LocalDate today = now.atZone(ZoneOffset.UTC).toLocalDate();
        Instant dayStart = today.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                .atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant monthStart = today.withDayOfMonth(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant endExclusive = dayStart.plusSeconds(86400);
        return new Windows(dayStart, weekStart, monthStart, endExclusive);
    }

    /**
     * 统计窗口。
     *
     * @param dayStart     当日 00:00（UTC）
     * @param weekStart    本周一 00:00（UTC）
     * @param monthStart   本月 1 日 00:00（UTC）
     * @param endExclusive 统计截止（不含，通常为次日 00:00 UTC）
     */
    public record Windows(Instant dayStart, Instant weekStart, Instant monthStart, Instant endExclusive) {
    }
}
