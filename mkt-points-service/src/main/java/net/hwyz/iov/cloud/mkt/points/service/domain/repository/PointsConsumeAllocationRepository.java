package net.hwyz.iov.cloud.mkt.points.service.domain.repository;

import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsConsumeAllocation;

import java.util.List;

/**
 * 消耗分摊仓储。
 *
 * @author hwyz_leo
 */
public interface PointsConsumeAllocationRepository {

    /**
     * 批量写入分摊记录。
     *
     * @param allocations 分摊记录
     */
    void insertAll(List<PointsConsumeAllocation> allocations);

    /**
     * 查询某消耗流水的全部分摊。
     *
     * @param ledgerId 消耗流水号
     * @return 分摊记录
     */
    List<PointsConsumeAllocation> findByLedgerId(String ledgerId);
}
