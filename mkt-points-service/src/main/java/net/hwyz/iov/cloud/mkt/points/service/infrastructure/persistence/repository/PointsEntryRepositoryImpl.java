package net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.repository;

import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.PointsType;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsEntry;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsEntryRepository;
import net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.converter.PointsConverter;
import net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.mapper.PointsEntryMapper;
import net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.po.PointsEntryPo;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * 入账明细仓储实现。
 *
 * @author hwyz_leo
 */
@Repository
@RequiredArgsConstructor
public class PointsEntryRepositoryImpl implements PointsEntryRepository {

    private final PointsEntryMapper pointsEntryMapper;

    @Override
    public void insert(PointsEntry entry) {
        pointsEntryMapper.insertPo(PointsConverter.fromDomain(entry));
    }

    @Override
    public Optional<PointsEntry> findByEntryId(String entryId) {
        return Optional.ofNullable(pointsEntryMapper.selectByEntryId(entryId))
                .map(PointsConverter::toDomain);
    }

    @Override
    public Optional<PointsEntry> findByRequestId(PointsType pointsType, String requestId) {
        return Optional.ofNullable(pointsEntryMapper.selectByRequestId(pointsType.name(), requestId))
                .map(PointsConverter::toDomain);
    }

    @Override
    public List<PointsEntry> lockAllocatable(String userId, PointsType pointsType, Instant now) {
        return PointsConverter.map(pointsEntryMapper.selectAllocatableForUpdate(userId, pointsType.name(), now),
                PointsConverter::toDomain);
    }

    @Override
    public List<PointsEntry> lockExpired(Instant now, int batchSize) {
        return PointsConverter.map(pointsEntryMapper.selectExpiredForUpdate(now, batchSize),
                PointsConverter::toDomain);
    }

    @Override
    public int update(PointsEntry entry) {
        return pointsEntryMapper.updateRemaining(PointsConverter.fromDomain(entry));
    }
}
