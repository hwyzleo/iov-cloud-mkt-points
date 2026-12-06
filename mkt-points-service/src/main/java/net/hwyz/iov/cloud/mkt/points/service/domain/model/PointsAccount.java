package net.hwyz.iov.cloud.mkt.points.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.AccountStatus;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.PointsType;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsErrorCode;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsException;
import net.hwyz.iov.cloud.mkt.points.service.common.util.PointsGuard;

import java.time.Instant;

/**
 * 积分账户聚合根（D-001）。
 * <p>
 * 余额、累计获取、累计消耗只能通过本聚合的行为派生更新，不存在直接改余额的入口；
 * 冻结账户拒绝获取、消耗与调整，查询不受影响。
 *
 * @author hwyz_leo
 */
@Getter
@Builder
@AllArgsConstructor
public class PointsAccount {

    private final Long id;

    private final String userId;

    private final PointsType pointsType;

    private long balance;

    private long totalEarned;

    private long totalConsumed;

    private AccountStatus status;

    private Integer lockVersion;

    private String createBy;

    private Instant createTime;

    private String modifyBy;

    private Instant modifyTime;

    /**
     * 惰性开户：余额 0、状态 ENABLED、版本 0。
     *
     * @param userId     用户标识
     * @param pointsType 点数类型
     * @param operator   操作者（内部服务身份或 system）
     * @param now        当前时间
     * @return 新账户
     */
    public static PointsAccount open(String userId, PointsType pointsType, String operator, Instant now) {
        return PointsAccount.builder()
                .userId(userId)
                .pointsType(pointsType)
                .balance(0)
                .totalEarned(0)
                .totalConsumed(0)
                .status(AccountStatus.ENABLED)
                .lockVersion(0)
                .createBy(operator)
                .createTime(now)
                .modifyBy(operator)
                .modifyTime(now)
                .build();
    }

    /**
     * 冻结账户禁止变动。
     */
    public void ensureEnabled() {
        if (status == AccountStatus.FROZEN) {
            throw new PointsException(PointsErrorCode.POINTS_ACCOUNT_FROZEN);
        }
    }

    /**
     * 是否正常状态。
     *
     * @return true = ENABLED
     */
    public boolean isEnabled() {
        return status == AccountStatus.ENABLED;
    }

    /**
     * 获取入账（含人工发放）：余额与累计获取同步增加。
     *
     * @param amount   数量（> 0）
     * @param operator 操作者
     * @param now      当前时间
     */
    public void grant(long amount, String operator, Instant now) {
        ensureEnabled();
        PointsGuard.requirePositive(amount, "amount");
        balance = PointsGuard.addExact(balance, amount);
        totalEarned = PointsGuard.addExact(totalEarned, amount);
        touch(operator, now);
    }

    /**
     * 消耗（含人工扣减）：余额与累计消耗同步减少，余额不得为负。
     *
     * @param amount   数量（> 0）
     * @param operator 操作者
     * @param now      当前时间
     */
    public void deduct(long amount, String operator, Instant now) {
        ensureEnabled();
        PointsGuard.requirePositive(amount, "amount");
        if (balance < amount) {
            throw new PointsException(PointsErrorCode.POINTS_INSUFFICIENT_BALANCE);
        }
        balance -= amount;
        totalConsumed = PointsGuard.addExact(totalConsumed, amount);
        touch(operator, now);
    }

    /**
     * 到期清零：只减少余额，不计入累计消耗。
     *
     * @param amount   数量（> 0）
     * @param operator 操作者
     * @param now      当前时间
     */
    public void decreaseForExpire(long amount, String operator, Instant now) {
        PointsGuard.requirePositive(amount, "amount");
        if (balance < amount) {
            throw new PointsException(PointsErrorCode.POINTS_TEMPORARILY_UNAVAILABLE,
                    "账户余额与到期明细不一致，拒绝部分清零");
        }
        balance -= amount;
        touch(operator, now);
    }

    /**
     * 消耗撤销回补：余额增加，净累计消耗回冲（不小于 0）。
     *
     * @param amount   回补数量（>= 0）
     * @param operator 操作者
     * @param now      当前时间
     */
    public void refund(long amount, String operator, Instant now) {
        if (amount < 0) {
            throw PointsException.invalidArgument("回补数量不能为负数");
        }
        balance = PointsGuard.addExact(balance, amount);
        totalConsumed = totalConsumed <= amount ? 0 : totalConsumed - amount;
        touch(operator, now);
    }

    /**
     * 变更状态（冻结/解冻），重复设置幂等。
     *
     * @param target   目标状态
     * @param operator 操作者
     * @param now      当前时间
     */
    public void changeStatus(AccountStatus target, String operator, Instant now) {
        if (target == null) {
            throw PointsException.invalidArgument("status 不能为空");
        }
        if (status == target) {
            return;
        }
        status = target;
        touch(operator, now);
    }

    private void touch(String operator, Instant now) {
        this.modifyBy = operator;
        this.modifyTime = now;
    }

    /**
     * 标记已持久化：乐观锁版本递增（与数据库 lock_version + 1 保持一致）。
     */
    public void markUpdated() {
        this.lockVersion = this.lockVersion == null ? 1 : this.lockVersion + 1;
    }
}
