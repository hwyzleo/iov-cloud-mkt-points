package net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.mapper;

import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsLedgerSearchCriteria;
import net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.po.PointsLedgerPo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.Instant;
import java.util.List;

/**
 * 积分流水 Mapper（只增不改）。
 *
 * @author hwyz_leo
 */
@Mapper
public interface PointsLedgerMapper {

    /**
     * 写入不可变流水。
     *
     * @param po 流水
     * @return 影响行数
     */
    int insertPo(PointsLedgerPo po);

    /**
     * 按流水号查询。
     *
     * @param ledgerId 流水号
     * @return 流水
     */
    PointsLedgerPo selectByLedgerId(@Param("ledgerId") String ledgerId);

    /**
     * 按幂等键查询。
     *
     * @param pointsType 点数类型
     * @param requestId  幂等键
     * @return 流水
     */
    PointsLedgerPo selectByRequestId(@Param("pointsType") String pointsType,
                                     @Param("requestId") String requestId);

    /**
     * 条件检索流水（物理分页）。
     *
     * @param criteria 检索条件
     * @return 流水列表
     */
    List<PointsLedgerPo> selectPoByCriteria(@Param("criteria") PointsLedgerSearchCriteria criteria);

    /**
     * 统计周期内指定方向的积分数量。
     *
     * @param pointsType 点数类型
     * @param userId     用户标识
     * @param direction  方向
     * @param sceneValue 场景值
     * @param beginTime  起始时间（含）
     * @param endTime    截止时间（不含）
     * @return 合计数量
     */
    Long sumPeriodAmount(@Param("pointsType") String pointsType,
                         @Param("userId") String userId,
                         @Param("direction") String direction,
                         @Param("sceneValue") String sceneValue,
                         @Param("beginTime") Instant beginTime,
                         @Param("endTime") Instant endTime);
}
