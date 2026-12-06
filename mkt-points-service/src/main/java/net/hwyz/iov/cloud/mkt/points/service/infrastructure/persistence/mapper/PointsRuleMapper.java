package net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.mapper;

import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsRuleSearchCriteria;
import net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.po.PointsRulePo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.Instant;
import java.util.List;

/**
 * 积分规则 Mapper。
 *
 * @author hwyz_leo
 */
@Mapper
public interface PointsRuleMapper {

    /**
     * 新增规则。
     *
     * @param po 规则
     * @return 影响行数
     */
    int insertPo(PointsRulePo po);

    /**
     * 按规则编码查询。
     *
     * @param ruleCode 规则编码
     * @return 规则
     */
    PointsRulePo selectByRuleCode(@Param("ruleCode") String ruleCode);

    /**
     * 查询场景下全部规则（含停用/过期）。
     *
     * @param sceneType  场景类型
     * @param sceneValue 场景值
     * @return 规则列表
     */
    List<PointsRulePo> selectByScene(@Param("sceneType") String sceneType,
                                     @Param("sceneValue") String sceneValue);

    /**
     * 查询场景下当前启用且有效的规则。
     *
     * @param sceneType  场景类型
     * @param sceneValue 场景值
     * @param now        服务端当前时间
     * @return 规则
     */
    PointsRulePo selectActiveByScene(@Param("sceneType") String sceneType,
                                     @Param("sceneValue") String sceneValue,
                                     @Param("now") Instant now);

    /**
     * 按乐观锁版本更新规则。
     *
     * @param po                  规则
     * @param expectedLockVersion 期望版本
     * @return 影响行数
     */
    int updateWithLock(@Param("po") PointsRulePo po,
                       @Param("expectedLockVersion") int expectedLockVersion);

    /**
     * 条件检索规则（物理分页）。
     *
     * @param criteria 检索条件
     * @return 规则列表
     */
    List<PointsRulePo> selectPoByCriteria(@Param("criteria") PointsRuleSearchCriteria criteria);
}
