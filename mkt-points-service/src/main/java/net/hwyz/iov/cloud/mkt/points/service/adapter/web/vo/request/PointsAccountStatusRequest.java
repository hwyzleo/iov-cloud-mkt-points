package net.hwyz.iov.cloud.mkt.points.service.adapter.web.vo.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 账户状态变更请求。
 *
 * @author hwyz_leo
 */
@Data
public class PointsAccountStatusRequest {

    /**
     * 点数类型（缺省 POINTS）
     */
    private String pointsType;

    /**
     * 目标状态 ENABLED / FROZEN
     */
    @NotBlank
    private String status;

    /**
     * 期望乐观锁版本
     */
    private Integer expectedLockVersion;
}
