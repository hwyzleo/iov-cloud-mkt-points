package net.hwyz.iov.cloud.mkt.points.api.vo.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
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
public class PointsEarnResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 流水号
     */
    private String ledgerId;

    /**
     * 入账明细标识
     */
    private String entryId;

    /**
     * 用户标识
     */
    private String userId;

    /**
     * 点数类型
     */
    private String pointsType;

    /**
     * 本次获取数量
     */
    private Long amount;

    /**
     * 变动后余额
     */
    private Long balanceAfter;

    /**
     * 入账到期时间（UTC）
     */
    private Instant expireAt;

    /**
     * 发生时间（UTC）
     */
    private Instant occurredAt;
}
