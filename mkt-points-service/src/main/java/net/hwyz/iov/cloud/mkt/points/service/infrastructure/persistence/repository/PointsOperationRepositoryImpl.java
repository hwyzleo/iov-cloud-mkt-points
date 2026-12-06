package net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.repository;

import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsOperation;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsOperationSearchCriteria;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsOperationRepository;
import net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.converter.PointsConverter;
import net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.mapper.PointsOperationMapper;
import net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.po.PointsOperationPo;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 运营操作留痕仓储实现。
 *
 * @author hwyz_leo
 */
@Repository
@RequiredArgsConstructor
public class PointsOperationRepositoryImpl implements PointsOperationRepository {

    private final PointsOperationMapper pointsOperationMapper;

    @Override
    public void insert(PointsOperation operation) {
        pointsOperationMapper.insertPo(PointsConverter.fromDomain(operation));
    }

    @Override
    public List<PointsOperation> search(PointsOperationSearchCriteria criteria) {
        List<PointsOperationPo> poList = pointsOperationMapper.selectPoByCriteria(criteria);
        return PointsConverter.preservePage(poList, PointsConverter.map(poList, PointsConverter::toDomain));
    }
}
