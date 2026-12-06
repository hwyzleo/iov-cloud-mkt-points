package net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.repository;

import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.PointsType;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsAccount;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsAccountSearchCriteria;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsAccountRepository;
import net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.converter.PointsConverter;
import net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.mapper.PointsAccountMapper;
import net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.po.PointsAccountPo;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * 积分账户仓储实现（惰性开户 + 行锁串行化）。
 *
 * @author hwyz_leo
 */
@Repository
@RequiredArgsConstructor
public class PointsAccountRepositoryImpl implements PointsAccountRepository {

    private final PointsAccountMapper pointsAccountMapper;

    @Override
    public Optional<PointsAccount> findByUserAndType(String userId, PointsType pointsType) {
        return Optional.ofNullable(pointsAccountMapper.selectByUserAndType(userId, pointsType.name()))
                .map(PointsConverter::toDomain);
    }

    @Override
    public PointsAccount lockOrOpen(String userId, PointsType pointsType, String operator, Instant now) {
        PointsAccount opened = PointsAccount.open(userId, pointsType, operator, now);
        // 先以幂等 INSERT 建立/锁定账户行，再 SELECT ... FOR UPDATE：
        // 避免“对缺失行 SELECT FOR UPDATE”的断档锁在并发开户时互相等待造成死锁。
        pointsAccountMapper.insertIgnoreExisting(PointsConverter.fromDomain(opened));
        PointsAccountPo locked = pointsAccountMapper.selectByUserAndTypeForUpdate(userId, pointsType.name());
        if (locked == null) {
            throw new IllegalStateException("积分账户开户后读取失败");
        }
        return PointsConverter.toDomain(locked);
    }

    @Override
    public int update(PointsAccount account, int expectedLockVersion) {
        return pointsAccountMapper.updateWithLock(PointsConverter.fromDomain(account), expectedLockVersion);
    }

    @Override
    public List<PointsAccount> search(PointsAccountSearchCriteria criteria) {
        List<PointsAccountPo> poList = pointsAccountMapper.selectPoByCriteria(criteria);
        return PointsConverter.preservePage(poList, PointsConverter.map(poList, PointsConverter::toDomain));
    }
}
