package net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.repository;

import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsConsumeAllocation;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsConsumeAllocationRepository;
import net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.converter.PointsConverter;
import net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.mapper.PointsConsumeAllocationMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 消耗分摊仓储实现。
 *
 * @author hwyz_leo
 */
@Repository
@RequiredArgsConstructor
public class PointsConsumeAllocationRepositoryImpl implements PointsConsumeAllocationRepository {

    private final PointsConsumeAllocationMapper pointsConsumeAllocationMapper;

    @Override
    public void insertAll(List<PointsConsumeAllocation> allocations) {
        for (PointsConsumeAllocation allocation : allocations) {
            pointsConsumeAllocationMapper.insertPo(PointsConverter.fromDomain(allocation));
        }
    }

    @Override
    public List<PointsConsumeAllocation> findByLedgerId(String ledgerId) {
        return PointsConverter.map(pointsConsumeAllocationMapper.selectByLedgerId(ledgerId),
                PointsConverter::toDomain);
    }
}
