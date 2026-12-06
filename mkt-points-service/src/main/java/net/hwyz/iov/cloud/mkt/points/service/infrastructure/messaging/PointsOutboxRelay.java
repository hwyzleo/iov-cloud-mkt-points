package net.hwyz.iov.cloud.mkt.points.service.infrastructure.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsOutboxRecord;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsOutboxRepository;
import net.hwyz.iov.cloud.mkt.points.service.infrastructure.config.PointsProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 积分事件发件箱中继（D-007）。
 * <p>
 * 有界批次扫描 PENDING / 到期的 FAILED_RETRYABLE，仅在 Broker 确认后标记 PUBLISHED；
 * 失败按指数退避重试，超过上限置 DEAD 并告警。中继不参与业务事务：
 * 发布失败不回滚已提交的积分变动，下游凭 ledgerId/requestId 幂等消费。
 *
 * @author hwyz_leo
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "points.outbox.relay", name = "enabled", havingValue = "true",
        matchIfMissing = true)
public class PointsOutboxRelay {

    private static final int MAX_ERROR_LENGTH = 2000;

    private final PointsOutboxRepository pointsOutboxRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final PointsProperties pointsProperties;
    private final Clock clock;

    /**
     * 定时扫描并投递（周期可配置）。
     */
    @Scheduled(fixedDelayString = "${points.outbox.relay.scan-interval-ms:10000}")
    public void relay() {
        try {
            relayBatch();
        } catch (Exception e) {
            log.error("积分事件发件箱中继执行失败: {}", e.getMessage(), e);
        }
    }

    /**
     * 投递一批待发布事件（可被测试同步调用）。
     *
     * @return 扫描条数
     */
    public int relayBatch() {
        PointsProperties.Relay relay = pointsProperties.getOutbox().getRelay();
        Instant now = clock.instant();
        List<PointsOutboxRecord> records = pointsOutboxRepository.listPublishable(now, relay.getBatchSize());
        if (records.isEmpty()) {
            return 0;
        }
        log.info("积分发件箱扫描到 {} 条待投递事件", records.size());
        for (PointsOutboxRecord record : records) {
            relayOne(record, relay);
        }
        return records.size();
    }

    private void relayOne(PointsOutboxRecord record, PointsProperties.Relay relay) {
        try {
            kafkaTemplate.send(record.getTopic(), record.getMessageKey(), record.getPayload())
                    .get(relay.getSendTimeoutSeconds(), TimeUnit.SECONDS);
            pointsOutboxRepository.markPublished(record.getId(), clock.instant());
            log.info("积分事件发布成功: eventId={}, topic={}, key={}",
                    record.getEventId(), record.getTopic(), record.getMessageKey());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            handleFailure(record, relay, e);
        } catch (Exception e) {
            handleFailure(record, relay, e);
        }
    }

    private void handleFailure(PointsOutboxRecord record, PointsProperties.Relay relay, Exception e) {
        Instant now = clock.instant();
        int retryCount = (record.getRetryCount() == null ? 0 : record.getRetryCount()) + 1;
        String error = truncate(e.getMessage());
        if (retryCount >= relay.getMaxRetry()) {
            pointsOutboxRepository.markDead(record.getId(), retryCount, error, now);
            log.error("积分事件置 DEAD，需人工处置: eventId={}, retryCount={}, error={}",
                    record.getEventId(), retryCount, error);
            return;
        }
        Instant nextRetryTime = now.plusMillis(backoffMillis(relay, retryCount));
        pointsOutboxRepository.markRetryable(record.getId(), retryCount, nextRetryTime, error, now);
        log.warn("积分事件发布失败，安排重试: eventId={}, retryCount={}, nextRetryTime={}, error={}",
                record.getEventId(), retryCount, nextRetryTime, error);
    }

    /**
     * 指数退避：base × 2^(retryCount-1)，封顶 maxBackoffMs。
     *
     * @param relay      中继配置
     * @param retryCount 已重试次数
     * @return 退避毫秒
     */
    long backoffMillis(PointsProperties.Relay relay, int retryCount) {
        long backoff = relay.getBaseBackoffMs() << Math.min(retryCount - 1, 16);
        return Math.min(backoff, relay.getMaxBackoffMs());
    }

    private String truncate(String error) {
        if (error == null) {
            return null;
        }
        return error.length() <= MAX_ERROR_LENGTH ? error : error.substring(0, MAX_ERROR_LENGTH - 3) + "...";
    }
}
