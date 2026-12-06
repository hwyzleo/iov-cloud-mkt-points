package net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.mapper;

import net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.po.PointsConsumeAllocationPo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 消耗分摊 Mapper。
 *
 * @author hwyz_leo
 */
@Mapper
public interface PointsConsumeAllocationMapper {

    /**
     * 新增分摊记录。
     *
     * @param po 分摊记录
     * @return 影响行数
     */
    int insertPo(PointsConsumeAllocationPo po);

    /**
     * 查询某消耗流水的全部分摊。
     *
     * @param ledgerId 消耗流水号
     * @return 分摊记录
     */
    List<PointsConsumeAllocationPo> selectByLedgerId(@Param("ledgerId") String ledgerId);
}
