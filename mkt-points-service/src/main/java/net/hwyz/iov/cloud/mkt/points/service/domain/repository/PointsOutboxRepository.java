package net.hwyz.iov.cloud.mkt.points.service.domain.repository;

import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsOutboxRecord;

import java.time.Instant;
import java.util.List;

/**
 * 事务性事件发件箱仓储。
 *
 * @author hwyz_leo
 */
public interface PointsOutboxRepository {

    /**
     * 写入待投递事件（与流水同事务）。
     *
     * @param record 事件记录
     */
    void insert(PointsOutboxRecord record);

    /**
     * 扫描可投递记录（PENDING 或到期的 FAILED_RETRYABLE）。
     *
     * @param now   当前时间
     * @param limit 单批上限
     * @return 事件记录
     */
    List<PointsOutboxRecord> listPublishable(Instant now, int limit);

    /**
     * 标记已发布。
     *
     * @param id  主键
     * @param now 当前时间
     * @return 影响行数
     */
    int markPublished(Long id, Instant now);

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
    int markRetryable(Long id, int retryCount, Instant nextRetryTime, String error, Instant now);

    /**
     * 标记需人工处置。
     *
     * @param id         主键
     * @param retryCount 已重试次数
     * @param error      脱敏错误
     * @param now        当前时间
     * @return 影响行数
     */
    int markDead(Long id, int retryCount, String error, Instant now);
}
