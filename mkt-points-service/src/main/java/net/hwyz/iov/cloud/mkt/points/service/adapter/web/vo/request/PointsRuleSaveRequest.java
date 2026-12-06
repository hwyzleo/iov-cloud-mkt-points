package net.hwyz.iov.cloud.mkt.points.service.adapter.web.vo.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.time.Instant;

/**
 * 规则维护请求（新建/更新）。
 *
 * @author hwyz_leo
 */
@Data
public class PointsRuleSaveRequest {

    /**
     * 规则编码（新建必填，更新时作为路径参数）
     */
    private String ruleCode;

    /**
     * 规则名称
     */
    @NotBlank
    private String ruleName;

    /**
     * 场景类型 EARN / CONSUME（新建必填）
     */
    private String sceneType;

    /**
     * 场景值（新建必填）
     */
    private String sceneValue;

    /**
     * 积分值
     */
    private Long pointsValue;

    /**
     * 单次上限
     */
    private Long singleLimit;

    /**
     * 日上限
     */
    private Long dailyLimit;

    /**
     * 周上限
     */
    private Long weeklyLimit;

    /**
     * 月上限
     */
    private Long monthlyLimit;

    /**
     * 入账有效期（天，空则用全局默认）
     */
    private Integer validDays;

    /**
     * 生效时间（UTC）
     */
    private Instant validFrom;

    /**
     * 失效时间（UTC）
     */
    private Instant validTo;

    /**
     * 状态 ENABLED / DISABLED
     */
    private String status;

    /**
     * 期望乐观锁版本（更新时必填，避免覆盖他人修改）
     */
    private Integer expectedLockVersion;
}
