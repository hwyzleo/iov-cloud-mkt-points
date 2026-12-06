package net.hwyz.iov.cloud.mkt.points.service.adapter.web.vo.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * 管理端流水响应（不含敏感个人信息）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PointsLedgerResponse {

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
