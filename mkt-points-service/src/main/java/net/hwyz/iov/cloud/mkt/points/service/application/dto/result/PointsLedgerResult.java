package net.hwyz.iov.cloud.mkt.points.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * 积分流水查询结果。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PointsLedgerResult {

    private String ledgerId;

    private String userId;

    private String pointsType;

    private String direction;

    private Long amount;

    private Long balanceAfter;

    private String sourceType;

    private String consumeType;

    private String bizId;

    private String requestId;

    private String refLedgerId;

    private String operator;

    private Instant occurredAt;

    private String remark;
}
