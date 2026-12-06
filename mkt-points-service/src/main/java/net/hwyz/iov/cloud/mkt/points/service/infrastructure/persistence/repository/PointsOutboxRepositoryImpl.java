package net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.repository;

import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsOutboxRecord;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsOutboxRepository;
import net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.converter.PointsConverter;
import net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.mapper.PointsOutboxMapper;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

/**
 * 事务性事件发件箱仓储实现。
 *
 * @author hwyz_leo
 */
@Repository
@RequiredArgsConstructor
public class PointsOutboxRepositoryImpl implements PointsOutboxRepository {

    private final PointsOutboxMapper pointsOutboxMapper;

    @Override
    public void insert(PointsOutboxRecord record) {
        pointsOutboxMapper.insertPo(PointsConverter.fromDomain(record));
    }

    @Override
    public List<PointsOutboxRecord> listPublishable(Instant now, int limit) {
        return PointsConverter.map(pointsOutboxMapper.selectPublishable(now, limit),
                PointsConverter::toDomain);
    }

    @Override
    public int markPublished(Long id, Instant now) {
        return pointsOutboxMapper.markPublished(id, now);
    }

    @Override
    public int markRetryable(Long id, int retryCount, Instant nextRetryTime, String error, Instant now) {
        return pointsOutboxMapper.markRetryable(id, retryCount, nextRetryTime, error, now);
    }

    @Override
    public int markDead(Long id, int retryCount, String error, Instant now) {
        return pointsOutboxMapper.markDead(id, retryCount, error, now);
    }
}
