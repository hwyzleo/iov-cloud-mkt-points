package net.hwyz.iov.cloud.mkt.points.service.domain.repository;

import net.hwyz.iov.cloud.mkt.points.service.common.enums.PointsType;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsEntry;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * 入账明细仓储。
 *
 * @author hwyz_leo
 */
public interface PointsEntryRepository {

    /**
     * 新增入账明细。
     *
     * @param entry 明细
     */
    void insert(PointsEntry entry);

    /**
     * 按明细标识查询。
     *
     * @param entryId 明细标识
     * @return 明细
     */
    Optional<PointsEntry> findByEntryId(String entryId);

    /**
     * 按幂等键查询入账明细。
     *
     * @param pointsType 点数类型
     * @param requestId  幂等键
     * @return 明细
     */
    Optional<PointsEntry> findByRequestId(PointsType pointsType, String requestId);

    /**
     * 锁定可 FIFO 扣减的明细（expire_at ASC, id ASC）。
     *
     * @param userId     用户标识
     * @param pointsType 点数类型
     * @param now        服务端当前时间
     * @return 明细列表（行锁）
     */
    List<PointsEntry> lockAllocatable(String userId, PointsType pointsType, Instant now);

    /**
     * 锁定已到期且仍有剩余的明细（批量）。
     *
     * @param now       服务端当前时间
     * @param batchSize 单批上限
     * @return 明细列表（行锁）
     */
    List<PointsEntry> lockExpired(Instant now, int batchSize);

    /**
     * 更新剩余数量与状态。
     *
     * @param entry 明细
     * @return 影响行数
     */
    int update(PointsEntry entry);
}
