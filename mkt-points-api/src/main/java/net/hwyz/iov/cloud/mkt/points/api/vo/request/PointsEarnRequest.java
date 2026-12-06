package net.hwyz.iov.cloud.mkt.points.api.vo.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 内部积分获取请求。
 * <p>
 * MKT-POINTS-DSN-CR-001 D-002：金额为正整数，请求必带幂等键 {@code requestId} 与业务标识 {@code bizId}；
 * 请求体不得自报操作者，调用方身份由受信服务身份决定。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PointsEarnRequest implements Serializable {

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
     * 获取场景（如 COMMUNITY_POST、DAILY_CHECK_IN）
     */
    private String sourceType;

    /**
     * 获取数量（> 0）
     */
    private Long amount;

    /**
     * 幂等键（调用方生成，全局唯一）
     */
    private String requestId;

    /**
     * 业务标识（如帖子 ID、签到日期）
     */
    private String bizId;
}
