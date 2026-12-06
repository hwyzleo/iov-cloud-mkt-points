package net.hwyz.iov.cloud.mkt.points.service.domain.service;

import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsErrorCode;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsException;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsEntry;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * FIFO 扣减规划（D-003）：按 expiring-first（expire_at ASC, id ASC）逐笔分摊。
 * <p>
 * 只做纯计算，不修改明细；余额不足时整体拒绝（由上层事务回滚保证不部分扣减）。
 *
 * @author hwyz_leo
 */
public final class FifoAllocator {

    private FifoAllocator() {
    }

    /**
     * 规划扣减分摊。
     *
     * @param entries 已按 FIFO 排序的候选明细（调用方保证 expire_at ASC, id ASC）
     * @param amount  需要扣减的数量（> 0）
     * @param now     服务端当前时间
     * @return 分摊计划
     */
    public static List<Allocation> plan(List<PointsEntry> entries, long amount, Instant now) {
        if (amount <= 0) {
            throw PointsException.invalidArgument("扣减数量必须大于 0");
        }
        List<Allocation> allocations = new ArrayList<>();
        long remaining = amount;
        for (PointsEntry entry : entries) {
            if (remaining == 0) {
                break;
            }
            if (!entry.allocatable(now)) {
                continue;
            }
            long take = Math.min(entry.getRemainingAmount(), remaining);
            allocations.add(new Allocation(entry, take));
            remaining -= take;
        }
        if (remaining > 0) {
            throw new PointsException(PointsErrorCode.POINTS_INSUFFICIENT_BALANCE,
                    "可用积分不足，缺少 " + remaining);
        }
        return allocations;
    }

    /**
     * 单笔分摊。
     *
     * @param entry  入账明细
     * @param amount 从该明细扣减的数量
     */
    public record Allocation(PointsEntry entry, long amount) {
    }
}
