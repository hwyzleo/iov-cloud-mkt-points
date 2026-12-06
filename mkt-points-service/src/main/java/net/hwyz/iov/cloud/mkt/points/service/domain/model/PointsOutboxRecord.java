package net.hwyz.iov.cloud.mkt.points.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.OutboxState;

import java.time.Instant;

/**
 * 事务性事件发件箱记录（D-007）。
 *
 * @author hwyz_leo
 */
@Getter
@Builder
@AllArgsConstructor
public class PointsOutboxRecord {

    private final Long id;

    private final String eventId;

    private final String eventType;

    private final String aggregateType;

    private final String aggregateId;

    private final String topic;

    private final String messageKey;

    private final String payload;

    private OutboxState publishState;

    private Integer retryCount;

    private Instant nextRetryTime;

    private Instant publishedAt;

    private String lastError;

    private final Instant createTime;

    private Instant modifyTime;

    /**
     * 标记已发布。
     *
     * @param now 当前时间
     */
    public void markPublished(Instant now) {
        this.publishState = OutboxState.PUBLISHED;
        this.publishedAt = now;
        this.nextRetryTime = null;
        this.lastError = null;
        this.modifyTime = now;
    }

    /**
     * 标记可重试。
     *
     * @param retryCount    已重试次数（含本次）
     * @param nextRetryTime 下次重试时间
     * @param error         脱敏错误
     * @param now           当前时间
     */
    public void markRetryable(int retryCount, Instant nextRetryTime, String error, Instant now) {
        this.publishState = OutboxState.FAILED_RETRYABLE;
        this.retryCount = retryCount;
        this.nextRetryTime = nextRetryTime;
        this.lastError = error;
        this.modifyTime = now;
    }

    /**
     * 标记需人工处置。
     *
     * @param retryCount 已重试次数
     * @param error      脱敏错误
     * @param now        当前时间
     */
    public void markDead(int retryCount, String error, Instant now) {
        this.publishState = OutboxState.DEAD;
        this.retryCount = retryCount;
        this.nextRetryTime = null;
        this.lastError = error;
        this.modifyTime = now;
    }
}
