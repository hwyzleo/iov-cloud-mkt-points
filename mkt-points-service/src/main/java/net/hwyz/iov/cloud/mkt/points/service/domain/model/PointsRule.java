package net.hwyz.iov.cloud.mkt.points.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.RuleStatus;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.SceneType;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsErrorCode;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsException;
import net.hwyz.iov.cloud.mkt.points.service.common.util.PointsGuard;

import java.time.Instant;

/**
 * 积分规则（D-004）。
 * <p>
 * 规则匹配键 = scene_type + scene_value + 有效期 + 状态；同一场景只允许一条启用规则。
 * 未匹配、停用或超限一律拒绝，不按缺省值放行。
 *
 * @author hwyz_leo
 */
@Getter
@Builder
@AllArgsConstructor
public class PointsRule {

    private final Long id;

    private final String ruleCode;

    private String ruleName;

    private final SceneType sceneType;

    private final String sceneValue;

    private long pointsValue;

    private Long singleLimit;

    private Long dailyLimit;

    private Long weeklyLimit;

    private Long monthlyLimit;

    private Integer validDays;

    private Instant validFrom;

    private Instant validTo;

    private RuleStatus status;

    private Integer lockVersion;

    private final String createBy;

    private final Instant createTime;

    private String modifyBy;

    private Instant modifyTime;

    /**
     * 规则在指定时刻是否生效。
     *
     * @param now 服务端当前时间
     * @return true = 启用且在有效期内
     */
    public boolean activeAt(Instant now) {
        if (status != RuleStatus.ENABLED) {
            return false;
        }
        if (validFrom != null && now.isBefore(validFrom)) {
            return false;
        }
        return validTo == null || !now.isAfter(validTo);
    }

    /**
     * 是否匹配场景。
     *
     * @param type  场景类型
     * @param value 场景值
     * @return true = 匹配
     */
    public boolean matchesScene(SceneType type, String value) {
        return sceneType == type && sceneValue.equals(value);
    }

    /**
     * 单次上限校验（AC-008）。
     *
     * @param amount 本次数量
     */
    public void validateSingleLimit(long amount) {
        if (singleLimit != null && amount > singleLimit) {
            throw new PointsException(PointsErrorCode.POINTS_LIMIT_EXCEEDED, "超过单次上限 " + singleLimit);
        }
    }

    /**
     * 周期上限校验（日/周/月，按 userId + sceneValue 统计）。
     *
     * @param dailyAmount   当日已发生数量
     * @param weeklyAmount  当周已发生数量
     * @param monthlyAmount 当月已发生数量
     * @param amount        本次数量
     */
    public void validatePeriodLimits(long dailyAmount, long weeklyAmount, long monthlyAmount, long amount) {
        validatePeriod("日", dailyLimit, dailyAmount, amount);
        validatePeriod("周", weeklyLimit, weeklyAmount, amount);
        validatePeriod("月", monthlyLimit, monthlyAmount, amount);
    }

    private void validatePeriod(String label, Long limit, long used, long amount) {
        if (limit == null) {
            return;
        }
        if (used >= limit || PointsGuard.addExact(used, amount) > limit) {
            throw new PointsException(PointsErrorCode.POINTS_LIMIT_EXCEEDED,
                    "超过" + label + "上限 " + limit + "（已发生 " + used + "）");
        }
    }

    /**
     * 标记已持久化：乐观锁版本递增（与数据库 lock_version + 1 保持一致）。
     */
    public void markUpdated() {
        this.lockVersion = this.lockVersion == null ? 1 : this.lockVersion + 1;
    }

    /**
     * 更新可运营字段（规则编码与场景不可变）。
     *
     * @param ruleName     名称
     * @param pointsValue  积分值
     * @param singleLimit  单次上限
     * @param dailyLimit   日上限
     * @param weeklyLimit  周上限
     * @param monthlyLimit 月上限
     * @param validDays    入账有效期天数
     * @param validFrom    生效时间
     * @param validTo      失效时间
     * @param status       状态
     * @param operator     操作者
     * @param now          当前时间
     */
    public void update(String ruleName, long pointsValue, Long singleLimit, Long dailyLimit, Long weeklyLimit,
                       Long monthlyLimit, Integer validDays, Instant validFrom, Instant validTo,
                       RuleStatus status, String operator, Instant now) {
        if (ruleName == null || ruleName.trim().isEmpty()) {
            throw PointsException.invalidArgument("规则名称不能为空");
        }
        PointsGuard.requirePositive(pointsValue, "pointsValue");
        validateLimits(singleLimit, dailyLimit, weeklyLimit, monthlyLimit);
        validateValidDays(validDays);
        validateValidWindow(validFrom, validTo);
        this.ruleName = ruleName.trim();
        this.pointsValue = pointsValue;
        this.singleLimit = singleLimit;
        this.dailyLimit = dailyLimit;
        this.weeklyLimit = weeklyLimit;
        this.monthlyLimit = monthlyLimit;
        this.validDays = validDays;
        this.validFrom = validFrom;
        this.validTo = validTo;
        this.status = status;
        this.modifyBy = operator;
        this.modifyTime = now;
    }

    /**
     * 变更启停状态。
     *
     * @param target   目标状态
     * @param operator 操作者
     * @param now      当前时间
     */
    public void changeStatus(RuleStatus target, String operator, Instant now) {
        if (target == null) {
            throw PointsException.invalidArgument("status 不能为空");
        }
        if (status == target) {
            return;
        }
        status = target;
        this.modifyBy = operator;
        this.modifyTime = now;
    }

    /**
     * 静态校验：上限非负、有效期天数与时间窗合法。
     *
     * @param singleLimit  单次上限
     * @param dailyLimit   日上限
     * @param weeklyLimit  周上限
     * @param monthlyLimit 月上限
     * @param validDays    有效期天数
     * @param validFrom    生效时间
     * @param validTo      失效时间
     */
    public static void validateLimits(Long singleLimit, Long dailyLimit, Long weeklyLimit, Long monthlyLimit) {
        PointsGuard.optionalNonNegative(singleLimit, "singleLimit");
        PointsGuard.optionalNonNegative(dailyLimit, "dailyLimit");
        PointsGuard.optionalNonNegative(weeklyLimit, "weeklyLimit");
        PointsGuard.optionalNonNegative(monthlyLimit, "monthlyLimit");
    }

    /**
     * 静态校验有效期天数。
     *
     * @param validDays 天数
     */
    public static void validateValidDays(Integer validDays) {
        if (validDays != null && (validDays <= 0 || validDays > 36500)) {
            throw PointsException.invalidArgument("validDays 必须在 1..36500 之间");
        }
    }

    /**
     * 静态校验有效期时间窗。
     *
     * @param validFrom 生效时间
     * @param validTo   失效时间
     */
    public static void validateValidWindow(Instant validFrom, Instant validTo) {
        if (validFrom != null && validTo != null && !validTo.isAfter(validFrom)) {
            throw PointsException.invalidArgument("validTo 必须晚于 validFrom");
        }
    }
}
