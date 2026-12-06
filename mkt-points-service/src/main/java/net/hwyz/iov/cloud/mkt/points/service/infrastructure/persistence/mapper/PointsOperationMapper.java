package net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.mapper;

import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsOperationSearchCriteria;
import net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.po.PointsOperationPo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 运营操作记录 Mapper。
 *
 * @author hwyz_leo
 */
@Mapper
public interface PointsOperationMapper {

    /**
     * 新增操作记录。
     *
     * @param po 操作记录
     * @return 影响行数
     */
    int insertPo(PointsOperationPo po);

    /**
     * 条件检索操作记录（物理分页）。
     *
     * @param criteria 检索条件
     * @return 操作记录
     */
    List<PointsOperationPo> selectPoByCriteria(@Param("criteria") PointsOperationSearchCriteria criteria);
}
