package net.hwyz.iov.cloud.mkt.points.api.vo.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.Instant;

/**
 * 积分流水出参（内部对账）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PointsLedgerResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 流水号
     */
    private String ledgerId;

    /**
     * 用户标识
     */
    private String userId;

    /**
     * 点数类型
     */
    private String pointsType;

    /**
     * 方向 EARN/CONSUME/EXPIRE/ADJUST_GRANT/ADJUST_DEDUCT/CONSUME_REFUND
     */
    private String direction;

    /**
     * 变动数量（正数）
     */
    private Long amount;

    /**
     * 变动后余额
     */
    private Long balanceAfter;

    /**
     * 获取场景
     */
    private String sourceType;

    /**
     * 消耗场景
     */
    private String consumeType;

    /**
     * 业务标识
     */
    private String bizId;

    /**
     * 幂等键
     */
    private String requestId;

    /**
     * 原消耗流水号（撤销时）
     */
    private String refLedgerId;

    /**
     * 操作者
     */
    private String operator;

    /**
     * 发生时间（UTC）
     */
    private Instant occurredAt;

    /**
     * 备注
     */
    private String remark;
}
