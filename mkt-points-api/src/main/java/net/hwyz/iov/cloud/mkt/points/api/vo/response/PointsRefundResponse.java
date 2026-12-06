package net.hwyz.iov.cloud.mkt.points.api.vo.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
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
public class PointsRefundResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 撤销流水号
     */
    private String ledgerId;

    /**
     * 原消耗流水号
     */
    private String refLedgerId;

    /**
     * 用户标识
     */
    private String userId;

    /**
     * 点数类型
     */
    private String pointsType;

    /**
     * 实际回补数量（已过期明细不回补）
     */
    private Long amount;

    /**
     * 变动后余额
     */
    private Long balanceAfter;

    /**
     * 发生时间（UTC）
     */
    private Instant occurredAt;
}
