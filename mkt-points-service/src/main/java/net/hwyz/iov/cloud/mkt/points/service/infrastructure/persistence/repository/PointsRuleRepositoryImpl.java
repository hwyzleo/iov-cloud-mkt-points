package net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.repository;

import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.SceneType;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsRule;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsRuleSearchCriteria;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsRuleRepository;
import net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.converter.PointsConverter;
import net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.mapper.PointsRuleMapper;
import net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.po.PointsRulePo;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * 积分规则仓储实现。
 *
 * @author hwyz_leo
 */
@Repository
@RequiredArgsConstructor
public class PointsRuleRepositoryImpl implements PointsRuleRepository {

    private final PointsRuleMapper pointsRuleMapper;

    @Override
    public void insert(PointsRule rule) {
        pointsRuleMapper.insertPo(PointsConverter.fromDomain(rule));
    }

    @Override
    public Optional<PointsRule> findByRuleCode(String ruleCode) {
        return Optional.ofNullable(pointsRuleMapper.selectByRuleCode(ruleCode)).map(PointsConverter::toDomain);
    }

    @Override
    public List<PointsRule> findByScene(SceneType sceneType, String sceneValue) {
        return PointsConverter.map(pointsRuleMapper.selectByScene(sceneType.name(), sceneValue),
                PointsConverter::toDomain);
    }

    @Override
    public Optional<PointsRule> findActiveByScene(SceneType sceneType, String sceneValue, Instant now) {
        return Optional.ofNullable(pointsRuleMapper.selectActiveByScene(sceneType.name(), sceneValue, now))
                .map(PointsConverter::toDomain);
    }

    @Override
    public int update(PointsRule rule, int expectedLockVersion) {
        return pointsRuleMapper.updateWithLock(PointsConverter.fromDomain(rule), expectedLockVersion);
    }

    @Override
    public List<PointsRule> search(PointsRuleSearchCriteria criteria) {
        List<PointsRulePo> poList = pointsRuleMapper.selectPoByCriteria(criteria);
        return PointsConverter.preservePage(poList, PointsConverter.map(poList, PointsConverter::toDomain));
    }
}
