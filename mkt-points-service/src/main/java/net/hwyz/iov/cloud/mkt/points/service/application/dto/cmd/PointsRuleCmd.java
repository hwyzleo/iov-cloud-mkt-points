package net.hwyz.iov.cloud.mkt.points.service.application.dto.cmd;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * 规则维护命令（D-004）：规则编码与场景不可变，变更走乐观锁。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PointsRuleCmd {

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

    private Integer expectedLockVersion;

    private String operator;
}
