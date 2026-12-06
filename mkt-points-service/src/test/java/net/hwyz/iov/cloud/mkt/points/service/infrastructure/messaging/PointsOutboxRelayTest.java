package net.hwyz.iov.cloud.mkt.points.service.infrastructure.messaging;

import net.hwyz.iov.cloud.mkt.points.service.common.enums.OutboxState;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsOutboxRecord;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsOutboxRepository;
import net.hwyz.iov.cloud.mkt.points.service.infrastructure.config.PointsProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 发件箱中继测试（D-007 / AT-008）。
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("积分事件中继 - 成功标记/退避重试/DEAD/指数退避")
class PointsOutboxRelayTest {

    private static final Instant NOW = Instant.parse("2026-12-06T00:00:00Z");

    @Mock
    private PointsOutboxRepository pointsOutboxRepository;
    @Mock
    private KafkaTemplate<String, String> kafkaTemplate;

    private PointsProperties properties;
    private PointsOutboxRelay relay;

    @BeforeEach
    void setUp() {
        properties = new PointsProperties();
        relay = new PointsOutboxRelay(pointsOutboxRepository, kafkaTemplate, properties,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    @DisplayName("Broker 确认后标记 PUBLISHED")
    void 发布成功标记已发布() {
        when(pointsOutboxRepository.listPublishable(any(), eq(100))).thenReturn(List.of(record(0)));
        when(kafkaTemplate.send(anyString(), anyString(), anyString()))
                .thenReturn(CompletableFuture.completedFuture((SendResult<String, String>) null));

        int scanned = relay.relayBatch();

        assertEquals(1, scanned);
        verify(pointsOutboxRepository).markPublished(eq(1L), any());
    }

    @Test
    @DisplayName("发布失败按指数退避标记可重试")
    void 发布失败安排重试() {
        when(pointsOutboxRepository.listPublishable(any(), eq(100))).thenReturn(List.of(record(0)));
        CompletableFuture<SendResult<String, String>> failed = new CompletableFuture<>();
        failed.completeExceptionally(new IllegalStateException("broker down"));
        when(kafkaTemplate.send(anyString(), anyString(), anyString())).thenReturn(failed);

        relay.relayBatch();

        verify(pointsOutboxRepository).markRetryable(eq(1L), eq(1),
                eq(NOW.plusMillis(5000)), anyString(), any());
        verify(pointsOutboxRepository, never()).markPublished(any(), any());
    }

    @Test
    @DisplayName("超过重试上限置 DEAD")
    void 超过上限置死信() {
        when(pointsOutboxRepository.listPublishable(any(), eq(100))).thenReturn(List.of(record(9)));
        CompletableFuture<SendResult<String, String>> failed = new CompletableFuture<>();
        failed.completeExceptionally(new IllegalStateException("broker down"));
        when(kafkaTemplate.send(anyString(), anyString(), anyString())).thenReturn(failed);

        relay.relayBatch();

        verify(pointsOutboxRepository).markDead(eq(1L), eq(10), anyString(), any());
    }

    @Test
    @DisplayName("指数退避封顶")
    void 指数退避封顶() {
        PointsProperties.Relay settings = properties.getOutbox().getRelay();
        assertEquals(5000, relay.backoffMillis(settings, 1));
        assertEquals(10000, relay.backoffMillis(settings, 2));
        assertEquals(300000, relay.backoffMillis(settings, 20));
    }

    @Test
    @DisplayName("无待投递记录时不做任何投递")
    void 无待投递记录() {
        when(pointsOutboxRepository.listPublishable(any(), anyInt())).thenReturn(List.of());

        assertEquals(0, relay.relayBatch());
        verify(kafkaTemplate, never()).send(anyString(), anyString(), anyString());
    }

    private PointsOutboxRecord record(int retryCount) {
        return PointsOutboxRecord.builder()
                .id(1L)
                .eventId("EV1")
                .eventType("EARN")
                .aggregateType("ACCOUNT")
                .aggregateId("U1:POINTS")
                .topic("mkt.points.changed")
                .messageKey("U1:POINTS")
                .payload("{}")
                .publishState(OutboxState.PENDING)
                .retryCount(retryCount)
                .createTime(NOW)
                .modifyTime(NOW)
                .build();
    }
}
