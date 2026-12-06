package net.hwyz.iov.cloud.mkt.points.service.domain.model;

import lombok.Builder;
import lombok.Getter;
import lombok.ToString;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.LedgerDirection;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.PointsType;

import java.time.Instant;

/**
 * 流水检索条件（AC-017）。
 *
 * @author hwyz_leo
 */
@Getter
@Builder
@ToString
public class PointsLedgerSearchCriteria {

    private final String userId;

    private final PointsType pointsType;

    private final LedgerDirection direction;

    private final String sourceType;

    private final String consumeType;

    private final String requestId;

    private final String bizId;

    private final Instant beginTime;

    private final Instant endTime;
}
