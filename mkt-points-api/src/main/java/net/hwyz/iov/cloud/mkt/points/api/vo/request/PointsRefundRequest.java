package net.hwyz.iov.cloud.mkt.points.api.vo.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 内部消耗撤销请求。
 * <p>
 * MKT-POINTS-DSN-CR-001 D-003：按原消耗流水 {@code ref_ledger_id} 回补对应入账明细，
 * 已过期明细不回补；重复调用凭 {@code requestId} 返回首次结果。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PointsRefundRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 用户标识（须与原消耗流水一致）
     */
    private String userId;

    /**
     * 点数类型（缺省 POINTS）
     */
    private String pointsType;

    /**
     * 幂等键（调用方生成，全局唯一）
     */
    private String requestId;

    /**
     * 业务标识（如退款单号）
     */
    private String bizId;

    /**
     * 撤销原因
     */
    private String reason;
}
