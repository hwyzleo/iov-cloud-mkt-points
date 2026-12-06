package net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.mapper;

import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsAccountSearchCriteria;
import net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.po.PointsAccountPo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 积分账户 Mapper。
 *
 * @author hwyz_leo
 */
@Mapper
public interface PointsAccountMapper {

    /**
     * 新增账户。
     *
     * @param po 账户
     * @return 影响行数
     */
    int insertPo(PointsAccountPo po);

    /**
     * 幂等开户：不存在则插入，存在则不做修改（仅取行锁，避免断档锁死锁）。
     *
     * @param po 账户
     * @return 影响行数
     */
    int insertIgnoreExisting(PointsAccountPo po);

    /**
     * 按账户身份查询。
     *
     * @param userId     用户标识
     * @param pointsType 点数类型
     * @return 账户
     */
    PointsAccountPo selectByUserAndType(@Param("userId") String userId,
                                        @Param("pointsType") String pointsType);

    /**
     * 按账户身份查询并加行锁（SELECT ... FOR UPDATE）。
     *
     * @param userId     用户标识
     * @param pointsType 点数类型
     * @return 账户
     */
    PointsAccountPo selectByUserAndTypeForUpdate(@Param("userId") String userId,
                                                 @Param("pointsType") String pointsType);

    /**
     * 按乐观锁版本更新账户。
     *
     * @param po                  账户
     * @param expectedLockVersion 期望版本
     * @return 影响行数
     */
    int updateWithLock(@Param("po") PointsAccountPo po,
                       @Param("expectedLockVersion") int expectedLockVersion);

    /**
     * 条件检索账户（物理分页）。
     *
     * @param criteria 检索条件
     * @return 账户列表
     */
    List<PointsAccountPo> selectPoByCriteria(@Param("criteria") PointsAccountSearchCriteria criteria);
}
