package net.hwyz.iov.cloud.mkt.points.service.domain.repository;

import net.hwyz.iov.cloud.mkt.points.service.common.enums.PointsType;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsAccount;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsAccountSearchCriteria;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * 积分账户仓储。
 *
 * @author hwyz_leo
 */
public interface PointsAccountRepository {

    /**
     * 按账户身份查询。
     *
     * @param userId     用户标识
     * @param pointsType 点数类型
     * @return 账户
     */
    Optional<PointsAccount> findByUserAndType(String userId, PointsType pointsType);

    /**
     * 锁定账户行；不存在时惰性开户（并发开户依赖唯一键）。
     *
     * @param userId     用户标识
     * @param pointsType 点数类型
     * @param operator   操作者
     * @param now        当前时间
     * @return 已锁定的账户
     */
    PointsAccount lockOrOpen(String userId, PointsType pointsType, String operator, Instant now);

    /**
     * 按乐观锁版本更新账户（余额、累计与状态）。
     *
     * @param account             账户
     * @param expectedLockVersion 期望版本
     * @return 影响行数（0 = 版本冲突）
     */
    int update(PointsAccount account, int expectedLockVersion);

    /**
     * 条件检索账户（物理分页）。
     *
     * @param criteria 检索条件
     * @return 账户列表
     */
    List<PointsAccount> search(PointsAccountSearchCriteria criteria);
}
