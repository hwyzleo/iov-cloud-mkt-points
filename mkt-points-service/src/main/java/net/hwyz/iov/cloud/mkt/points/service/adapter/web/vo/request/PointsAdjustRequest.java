package net.hwyz.iov.cloud.mkt.points.service.adapter.web.vo.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 人工调整请求。
 *
 * @author hwyz_leo
 */
@Data
public class PointsAdjustRequest {

    /**
     * 用户标识
     */
    @NotBlank
    private String userId;

    /**
     * 点数类型（缺省 POINTS）
     */
    private String pointsType;

    /**
     * 调整数量（> 0）
     */
    @NotNull
    private Long amount;

    /**
     * 幂等键（页面生成）
     */
    @NotBlank
    private String requestId;

    /**
     * 业务标识
     */
    private String bizId;

    /**
     * 调整原因（必填，留痕）
     */
    @NotBlank
    private String reason;
}
