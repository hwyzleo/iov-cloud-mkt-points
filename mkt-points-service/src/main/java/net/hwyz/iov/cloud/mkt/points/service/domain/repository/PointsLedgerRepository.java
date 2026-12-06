package net.hwyz.iov.cloud.mkt.points.service.domain.repository;

import net.hwyz.iov.cloud.mkt.points.service.common.enums.LedgerDirection;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.PointsType;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsLedger;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsLedgerSearchCriteria;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * 积分流水仓储（只增不改）。
 *
 * @author hwyz_leo
 */
public interface PointsLedgerRepository {

    /**
     * 写入不可变流水。
     *
     * @param ledger 流水
     */
    void insert(PointsLedger ledger);

    /**
     * 按幂等键查询流水。
     *
     * @param pointsType 点数类型
     * @param requestId  幂等键
     * @return 流水
     */
    Optional<PointsLedger> findByRequestId(PointsType pointsType, String requestId);

    /**
     * 按流水号查询。
     *
     * @param ledgerId 流水号
     * @return 流水
     */
    Optional<PointsLedger> findByLedgerId(String ledgerId);

    /**
     * 条件检索流水（物理分页）。
     *
     * @param criteria 检索条件
     * @return 流水列表
     */
    List<PointsLedger> search(PointsLedgerSearchCriteria criteria);

    /**
     * 统计周期内指定方向的积分数量（周期上限校验）。
     *
     * @param pointsType 点数类型
     * @param userId     用户标识
     * @param direction  方向
     * @param sceneValue 场景值（EARN/ADJUST_GRANT 匹配 source_type，其他匹配 consume_type）
     * @param beginTime  起始时间（含）
     * @param endTime    截止时间（不含）
     * @return 合计数量
     */
    long sumPeriodAmount(PointsType pointsType, String userId, LedgerDirection direction,
                         String sceneValue, Instant beginTime, Instant endTime);
}
