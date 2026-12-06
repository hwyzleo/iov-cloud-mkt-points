package net.hwyz.iov.cloud.mkt.points.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * 消耗撤销结果。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PointsRefundResult {

    private String ledgerId;

    private String refLedgerId;

    private String userId;

    private String pointsType;

    private Long amount;

    private Long balanceAfter;

    private Instant occurredAt;
}
