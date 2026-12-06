package net.hwyz.iov.cloud.mkt.points.api.vo.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.Instant;

/**
 * 积分账户余额。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PointsBalanceResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 用户标识
     */
    private String userId;

    /**
     * 点数类型
     */
    private String pointsType;

    /**
     * 可用余额
     */
    private Long balance;

    /**
     * 累计获取
     */
    private Long totalEarned;

    /**
     * 累计消耗
     */
    private Long totalConsumed;

    /**
     * 账户状态 ENABLED / FROZEN
     */
    private String status;

    /**
     * 最后更新时间（UTC）
     */
    private Instant updatedAt;
}
