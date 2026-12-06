package net.hwyz.iov.cloud.mkt.points.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.LedgerDirection;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.PointsType;

import java.time.Instant;

/**
 * 积分流水（不可变，D-001 / US-004）。
 *
 * @author hwyz_leo
 */
@Getter
@Builder
@AllArgsConstructor
public class PointsLedger {

    private final Long id;

    private final String ledgerId;

    private final String userId;

    private final PointsType pointsType;

    private final LedgerDirection direction;

    private final long amount;

    private final long balanceAfter;

    private final String sourceType;

    private final String consumeType;

    private final String bizId;

    private final String requestId;

    private final String refLedgerId;

    private final String operator;

    private final Instant occurredAt;

    private final String remark;

    private final String commandHash;
}
