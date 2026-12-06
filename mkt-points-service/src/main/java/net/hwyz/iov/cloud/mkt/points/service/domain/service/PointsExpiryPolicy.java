package net.hwyz.iov.cloud.mkt.points.service.domain.service;

import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsException;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsEntry;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsRule;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * 滚动有效期策略（D-005）：每笔入账独立到期时间，规则可覆盖全局默认。
 *
 * @author hwyz_leo
 */
public final class PointsExpiryPolicy {

    private PointsExpiryPolicy() {
    }

    /**
     * 计算入账到期时间。
     *
     * @param rule             命中的规则（可为空：人工发放）
     * @param now              服务端当前时间
     * @param defaultValidDays 全局默认有效期（天）
     * @return 到期时间
     */
    public static Instant computeExpireAt(PointsRule rule, Instant now, int defaultValidDays) {
        if (defaultValidDays <= 0) {
            throw PointsException.invalidArgument("默认有效期必须大于 0");
        }
        int days = rule != null && rule.getValidDays() != null ? rule.getValidDays() : defaultValidDays;
        return now.plus(days, ChronoUnit.DAYS);
    }

    /**
     * 明细是否已到期（统一使用服务端时间）。
     *
     * @param entry 入账明细
     * @param now   服务端当前时间
     * @return true = 已到期
     */
    public static boolean expired(PointsEntry entry, Instant now) {
        return !entry.getExpireAt().isAfter(now);
    }
}
