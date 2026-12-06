package net.hwyz.iov.cloud.mkt.points.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * 积分获取结果。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PointsEarnResult {

    private String ledgerId;

    private String entryId;

    private String userId;

    private String pointsType;

    private Long amount;

    private Long balanceAfter;

    private Instant expireAt;

    private Instant occurredAt;
}
