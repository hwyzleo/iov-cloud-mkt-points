package net.hwyz.iov.cloud.mkt.points.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.EntryStatus;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.PointsType;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsException;
import net.hwyz.iov.cloud.mkt.points.service.common.util.PointsGuard;

import java.time.Instant;

/**
 * 积分入账明细（D-001 / D-005）。
 * <p>
 * 每笔入账独立 {@code expireAt}，一经写入不可变；{@code remainingAmount} 为 FIFO 可扣数量。
 *
 * @author hwyz_leo
 */
@Getter
@Builder
@AllArgsConstructor
public class PointsEntry {

    private final Long id;

    private final String entryId;

    private final String userId;

    private final PointsType pointsType;

    private final String sourceType;

    private final long amount;

    private long remainingAmount;

    private final Instant expireAt;

    private final String requestId;

    private final String bizId;

    private EntryStatus status;

    private final String createBy;

    private final Instant createTime;

    private String modifyBy;

    private Instant modifyTime;

    /**
     * 新建入账明细。
     *
     * @param entryId   明细标识
     * @param userId    用户标识
     * @param pointsType 点数类型
     * @param sourceType 入账来源
     * @param amount    数量（> 0）
     * @param expireAt  到期时间
     * @param requestId 幂等键
     * @param bizId     业务标识
     * @param operator  操作者
     * @param now       当前时间
     * @return 入账明细
     */
    public static PointsEntry earn(String entryId, String userId, PointsType pointsType, String sourceType,
                                   long amount, Instant expireAt, String requestId, String bizId,
                                   String operator, Instant now) {
        PointsGuard.requirePositive(amount, "amount");
        if (expireAt == null || !expireAt.isAfter(now)) {
            throw PointsException.invalidArgument("expireAt 必须晚于当前时间");
        }
        return PointsEntry.builder()
                .entryId(entryId)
                .userId(userId)
                .pointsType(pointsType)
                .sourceType(sourceType)
                .amount(amount)
                .remainingAmount(amount)
                .expireAt(expireAt)
                .requestId(requestId)
                .bizId(bizId)
                .status(EntryStatus.ACTIVE)
                .createBy(operator)
                .createTime(now)
                .modifyBy(operator)
                .modifyTime(now)
                .build();
    }

    /**
     * 是否可被 FIFO 扣减：状态 ACTIVE、有剩余、且未过期。
     *
     * @param now 服务端当前时间
     * @return true = 可扣
     */
    public boolean allocatable(Instant now) {
        return status == EntryStatus.ACTIVE && remainingAmount > 0 && expireAt.isAfter(now);
    }

    /**
     * 扣减指定数量（不超过剩余量）。
     *
     * @param requested 期望扣减数量
     * @param operator  操作者
     * @param now       当前时间
     * @return 实际扣减数量
     */
    public long allocate(long requested, String operator, Instant now) {
        PointsGuard.requirePositive(requested, "allocate");
        if (requested > remainingAmount) {
            throw PointsException.invalidArgument("扣减数量超过入账明细剩余量");
        }
        remainingAmount -= requested;
        if (remainingAmount == 0) {
            status = EntryStatus.EXHAUSTED;
        }
        touch(operator, now);
        return requested;
    }

    /**
     * 撤销回补：恢复可扣数量（不超过原始入账数量），状态回到 ACTIVE。
     *
     * @param restoreAmount 回补数量
     * @param operator      操作者
     * @param now           当前时间
     */
    public void restore(long restoreAmount, String operator, Instant now) {
        PointsGuard.requirePositive(restoreAmount, "restore");
        if (remainingAmount + restoreAmount > amount) {
            throw PointsException.invalidArgument("回补数量超过原入账数量");
        }
        remainingAmount += restoreAmount;
        status = EntryStatus.ACTIVE;
        touch(operator, now);
    }

    /**
     * 到期清零。
     *
     * @param operator 操作者
     * @param now      当前时间
     * @return 被清零的数量
     */
    public long expire(String operator, Instant now) {
        long expired = remainingAmount;
        remainingAmount = 0;
        status = EntryStatus.EXPIRED;
        touch(operator, now);
        return expired;
    }

    private void touch(String operator, Instant now) {
        this.modifyBy = operator;
        this.modifyTime = now;
    }
}
