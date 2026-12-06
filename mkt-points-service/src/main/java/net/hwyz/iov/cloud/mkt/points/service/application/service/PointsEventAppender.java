package net.hwyz.iov.cloud.mkt.points.service.application.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.points.api.event.PointsChangedEvent;
import net.hwyz.iov.cloud.mkt.points.service.common.constant.PointsSystemConstants;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.OutboxState;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.PointsType;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsErrorCode;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsException;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsOutboxRecord;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsOutboxRepository;
import net.hwyz.iov.cloud.mkt.points.service.common.util.PointsIdGenerator;
import net.hwyz.iov.cloud.mkt.points.service.infrastructure.config.PointsProperties;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;

/**
 * 积分变动事件落库（D-007）：与流水在同一事务写 Outbox，保证「流水落库必有事件」。
 * <p>
 * 事件载荷不可变，schema 版本随事件携带；投递由中继在事务外完成。
 *
 * @author hwyz_leo
 */
@Component
@RequiredArgsConstructor
public class PointsEventAppender {

    private final PointsOutboxRepository pointsOutboxRepository;
    private final PointsProperties pointsProperties;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    /**
     * 写入积分变动事件。
     *
     * @param eventType   事件类型（与流水方向一致）
     * @param userId      用户标识
     * @param pointsType  点数类型
     * @param amount      变动数量
     * @param balanceAfter 变动后余额
     * @param sourceType  获取场景
     * @param consumeType 消耗场景
     * @param bizId       业务标识
     * @param requestId   幂等键
     * @param ledgerId    流水号
     */
    public void append(String eventType, String userId, PointsType pointsType, long amount, long balanceAfter,
                       String sourceType, String consumeType, String bizId, String requestId, String ledgerId) {
        Instant now = clock.instant();
        PointsChangedEvent event = PointsChangedEvent.builder()
                .eventId(PointsIdGenerator.eventId())
                .eventType(eventType)
                .userId(userId)
                .pointsType(pointsType.name())
                .amount(amount)
                .balanceAfter(balanceAfter)
                .sourceType(sourceType)
                .consumeType(consumeType)
                .bizId(bizId)
                .requestId(requestId)
                .ledgerId(ledgerId)
                .occurredAt(now)
                .schemaVersion(pointsProperties.getEvent().getSchemaVersion())
                .build();
        String payload;
        try {
            payload = objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException e) {
            throw new PointsException(PointsErrorCode.POINTS_TEMPORARILY_UNAVAILABLE, "积分事件序列化失败");
        }
        pointsOutboxRepository.insert(PointsOutboxRecord.builder()
                .eventId(event.getEventId())
                .eventType(eventType)
                .aggregateType(PointsSystemConstants.AGGREGATE_ACCOUNT)
                .aggregateId(userId + ":" + pointsType.name())
                .topic(pointsProperties.getEvent().getTopic())
                .messageKey(userId + ":" + pointsType.name())
                .payload(payload)
                .publishState(OutboxState.PENDING)
                .retryCount(0)
                .createTime(now)
                .modifyTime(now)
                .build());
    }
}
