package net.hwyz.iov.cloud.mkt.points.service.adapter.web.vo.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * 管理端人工调整响应。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PointsAdjustResponse {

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
