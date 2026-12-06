package net.hwyz.iov.cloud.mkt.points.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * 人工调整结果（发放返回入账明细，扣减无入账明细）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PointsAdjustResult {

    private String ledgerId;

    private String entryId;

    private String userId;

    private String pointsType;

    private String direction;

    private Long amount;

    private Long balanceAfter;

    private Instant expireAt;

    private Instant occurredAt;
}
