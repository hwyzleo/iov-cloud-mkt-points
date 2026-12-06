package net.hwyz.iov.cloud.mkt.points.service.adapter.web.vo.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 规则启停请求。
 *
 * @author hwyz_leo
 */
@Data
public class PointsRuleStatusRequest {

    /**
     * 目标状态 ENABLED / DISABLED
     */
    @NotBlank
    private String status;

    /**
     * 期望乐观锁版本
     */
    private Integer expectedLockVersion;
}
