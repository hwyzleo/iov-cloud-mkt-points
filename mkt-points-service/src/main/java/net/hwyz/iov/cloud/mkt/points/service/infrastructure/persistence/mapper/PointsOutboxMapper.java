package net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.mapper;

import net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.po.PointsOutboxPo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.Instant;
import java.util.List;

/**
 * 事务性事件发件箱 Mapper。
 *
 * @author hwyz_leo
 */
@Mapper
public interface PointsOutboxMapper {

    /**
     * 新增待投递事件。
     *
     * @param po 事件记录
     * @return 影响行数
     */
    int insertPo(PointsOutboxPo po);

    /**
     * 扫描可投递记录。
     *
     * @param now   当前时间
     * @param limit 单批上限
     * @return 事件记录
     */
    List<PointsOutboxPo> selectPublishable(@Param("now") Instant now,
                                           @Param("limit") int limit);

    /**
     * 标记已发布。
     *
     * @param id  主键
     * @param now 当前时间
     * @return 影响行数
     */
    int markPublished(@Param("id") Long id, @Param("now") Instant now);

    /**
     * 标记可重试。
     *
     * @param id            主键
     * @param retryCount    已重试次数
     * @param nextRetryTime 下次重试时间
     * @param error         脱敏错误
     * @param now           当前时间
     * @return 影响行数
     */
    int markRetryable(@Param("id") Long id,
                      @Param("retryCount") int retryCount,
                      @Param("nextRetryTime") Instant nextRetryTime,
                      @Param("error") String error,
                      @Param("now") Instant now);

    /**
     * 标记需人工处置。
     *
     * @param id         主键
     * @param retryCount 已重试次数
     * @param error      脱敏错误
     * @param now        当前时间
     * @return 影响行数
     */
    int markDead(@Param("id") Long id,
                 @Param("retryCount") int retryCount,
                 @Param("error") String error,
                 @Param("now") Instant now);
}
