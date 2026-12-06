package net.hwyz.iov.cloud.mkt.points.service.adapter.web.vo.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * 管理端规则响应。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PointsRuleResponse {

    private String ruleCode;

    private String ruleName;

    private String sceneType;

    private String sceneValue;

    private Long pointsValue;

    private Long singleLimit;

    private Long dailyLimit;

    private Long weeklyLimit;

    private Long monthlyLimit;

    private Integer validDays;

    private Instant validFrom;

    private Instant validTo;

    private String status;

    private Integer lockVersion;

    private Instant updatedAt;
}
