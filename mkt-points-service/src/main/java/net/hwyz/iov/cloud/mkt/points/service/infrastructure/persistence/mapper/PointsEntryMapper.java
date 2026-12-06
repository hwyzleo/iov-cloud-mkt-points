package net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.mapper;

import net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.po.PointsEntryPo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.Instant;
import java.util.List;

/**
 * 积分入账明细 Mapper。
 *
 * @author hwyz_leo
 */
@Mapper
public interface PointsEntryMapper {

    /**
     * 新增入账明细。
     *
     * @param po 明细
     * @return 影响行数
     */
    int insertPo(PointsEntryPo po);

    /**
     * 按明细标识查询。
     *
     * @param entryId 明细标识
     * @return 明细
     */
    PointsEntryPo selectByEntryId(@Param("entryId") String entryId);

    /**
     * 按幂等键查询。
     *
     * @param pointsType 点数类型
     * @param requestId  幂等键
     * @return 明细
     */
    PointsEntryPo selectByRequestId(@Param("pointsType") String pointsType,
                                    @Param("requestId") String requestId);

    /**
     * 锁定可 FIFO 扣减的明细（expire_at ASC, id ASC）。
     *
     * @param userId     用户标识
     * @param pointsType 点数类型
     * @param now        服务端当前时间
     * @return 明细列表
     */
    List<PointsEntryPo> selectAllocatableForUpdate(@Param("userId") String userId,
                                                   @Param("pointsType") String pointsType,
                                                   @Param("now") Instant now);

    /**
     * 锁定已到期且仍有剩余的明细。
     *
     * @param now       服务端当前时间
     * @param batchSize 单批上限
     * @return 明细列表
     */
    List<PointsEntryPo> selectExpiredForUpdate(@Param("now") Instant now,
                                               @Param("batchSize") int batchSize);

    /**
     * 更新剩余数量与状态。
     *
     * @param po 明细
     * @return 影响行数
     */
    int updateRemaining(PointsEntryPo po);
}
