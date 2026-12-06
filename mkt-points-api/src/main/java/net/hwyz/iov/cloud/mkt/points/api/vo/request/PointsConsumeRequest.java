package net.hwyz.iov.cloud.mkt.points.api.vo.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 内部积分消耗请求。
 * <p>
 * MKT-POINTS-DSN-CR-001 D-003：按 FIFO 扣减，余额不足整体拒绝，不部分扣减；
 * {@code requestId} 为幂等键，重复调用返回首次结果。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PointsConsumeRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 用户标识
     */
    private String userId;

    /**
     * 点数类型（缺省 POINTS）
     */
    private String pointsType;

    /**
     * 消耗场景（如 MALL_REDEEM）
     */
    private String consumeType;

    /**
     * 消耗数量（> 0）
     */
    private Long amount;

    /**
     * 幂等键（调用方生成，全局唯一）
     */
    private String requestId;

    /**
     * 业务标识（如订单 ID）
     */
    private String bizId;
}
