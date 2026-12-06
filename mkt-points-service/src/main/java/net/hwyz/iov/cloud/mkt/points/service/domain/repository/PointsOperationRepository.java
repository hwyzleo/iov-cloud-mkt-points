package net.hwyz.iov.cloud.mkt.points.service.domain.repository;

import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsOperation;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsOperationSearchCriteria;

import java.util.List;

/**
 * 运营操作留痕仓储。
 *
 * @author hwyz_leo
 */
public interface PointsOperationRepository {

    /**
     * 写入操作记录（与业务同事务）。
     *
     * @param operation 操作记录
     */
    void insert(PointsOperation operation);

    /**
     * 条件检索操作记录（物理分页）。
     *
     * @param criteria 检索条件
     * @return 操作记录
     */
    List<PointsOperation> search(PointsOperationSearchCriteria criteria);
}
