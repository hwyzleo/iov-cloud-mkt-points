package net.hwyz.iov.cloud.mkt.points.service.domain.repository;

import net.hwyz.iov.cloud.mkt.points.service.common.enums.SceneType;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsRule;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsRuleSearchCriteria;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * 积分规则仓储。
 *
 * @author hwyz_leo
 */
public interface PointsRuleRepository {

    /**
     * 新增规则。
     *
     * @param rule 规则
     */
    void insert(PointsRule rule);

    /**
     * 按规则编码查询。
     *
     * @param ruleCode 规则编码
     * @return 规则
     */
    Optional<PointsRule> findByRuleCode(String ruleCode);

    /**
     * 查询场景下全部规则（含停用/过期，用于区分 NOT_FOUND 与 DISABLED）。
     *
     * @param sceneType  场景类型
     * @param sceneValue 场景值
     * @return 规则列表
     */
    List<PointsRule> findByScene(SceneType sceneType, String sceneValue);

    /**
     * 查询场景下当前启用且有效的规则（用于唯一启用校验）。
     *
     * @param sceneType  场景类型
     * @param sceneValue 场景值
     * @param now        服务端当前时间
     * @return 启用规则
     */
    Optional<PointsRule> findActiveByScene(SceneType sceneType, String sceneValue, Instant now);

    /**
     * 按乐观锁版本更新规则。
     *
     * @param rule                规则
     * @param expectedLockVersion 期望版本
     * @return 影响行数（0 = 版本冲突）
     */
    int update(PointsRule rule, int expectedLockVersion);

    /**
     * 条件检索规则（物理分页）。
     *
     * @param criteria 检索条件
     * @return 规则列表
     */
    List<PointsRule> search(PointsRuleSearchCriteria criteria);
}
