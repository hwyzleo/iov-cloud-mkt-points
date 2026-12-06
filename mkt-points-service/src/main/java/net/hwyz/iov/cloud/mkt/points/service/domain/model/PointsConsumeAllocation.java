package net.hwyz.iov.cloud.mkt.points.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

/**
 * 消耗分摊记录：原消耗流水 → 入账明细（撤销回补依据）。
 *
 * @author hwyz_leo
 */
@Getter
@Builder
@AllArgsConstructor
public class PointsConsumeAllocation {

    private final Long id;

    private final String ledgerId;

    private final String entryId;

    private final long amount;

    private final Instant createTime;
}
