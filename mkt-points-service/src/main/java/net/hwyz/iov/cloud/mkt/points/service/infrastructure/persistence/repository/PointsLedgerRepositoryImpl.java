package net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.repository;

import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.LedgerDirection;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.PointsType;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsLedger;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsLedgerSearchCriteria;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsLedgerRepository;
import net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.converter.PointsConverter;
import net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.mapper.PointsLedgerMapper;
import net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.po.PointsLedgerPo;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * 积分流水仓储实现（只增不改）。
 *
 * @author hwyz_leo
 */
@Repository
@RequiredArgsConstructor
public class PointsLedgerRepositoryImpl implements PointsLedgerRepository {

    private final PointsLedgerMapper pointsLedgerMapper;

    @Override
    public void insert(PointsLedger ledger) {
        pointsLedgerMapper.insertPo(PointsConverter.fromDomain(ledger));
    }

    @Override
    public Optional<PointsLedger> findByRequestId(PointsType pointsType, String requestId) {
        return Optional.ofNullable(pointsLedgerMapper.selectByRequestId(pointsType.name(), requestId))
                .map(PointsConverter::toDomain);
    }

    @Override
    public Optional<PointsLedger> findByLedgerId(String ledgerId) {
        return Optional.ofNullable(pointsLedgerMapper.selectByLedgerId(ledgerId))
                .map(PointsConverter::toDomain);
    }

    @Override
    public List<PointsLedger> search(PointsLedgerSearchCriteria criteria) {
        List<PointsLedgerPo> poList = pointsLedgerMapper.selectPoByCriteria(criteria);
        return PointsConverter.preservePage(poList, PointsConverter.map(poList, PointsConverter::toDomain));
    }

    @Override
    public long sumPeriodAmount(PointsType pointsType, String userId, LedgerDirection direction,
                                String sceneValue, Instant beginTime, Instant endTime) {
        Long sum = pointsLedgerMapper.sumPeriodAmount(pointsType.name(), userId, direction.name(),
                sceneValue, beginTime, endTime);
        return sum == null ? 0L : sum;
    }
}
