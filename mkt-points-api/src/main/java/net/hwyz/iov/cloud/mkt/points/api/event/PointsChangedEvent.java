package net.hwyz.iov.cloud.mkt.points.api.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.Instant;

/**
 * 积分变动事件（MKT-POINTS-DSN-CR-001 D-007）。
 * <p>
 * 与流水共享同一事实：事件由事务内 Outbox 落库后投递，{@code ledgerId} 与 {@code requestId}
 * 作为下游幂等键；{@code schemaVersion} 用于兼容演进。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PointsChangedEvent implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 事件唯一标识
     */
    private String eventId;

    /**
     * 事件类型：EARN/CONSUME/EXPIRE/ADJUST_GRANT/ADJUST_DEDUCT/CONSUME_REFUND
     */
    private String eventType;

    /**
     * 用户标识
     */
    private String userId;

    /**
     * 点数类型
     */
    private String pointsType;

    /**
     * 变动数量（正数）
     */
    private Long amount;

    /**
     * 变动后余额
     */
    private Long balanceAfter;

    /**
     * 获取场景
     */
    private String sourceType;

    /**
     * 消耗场景
     */
    private String consumeType;

    /**
     * 业务标识
     */
    private String bizId;

    /**
     * 幂等键
     */
    private String requestId;

    /**
     * 流水号
     */
    private String ledgerId;

    /**
     * 发生时间（UTC）
     */
    private Instant occurredAt;

    /**
     * 事件 schema 版本
     */
    private String schemaVersion;
}
