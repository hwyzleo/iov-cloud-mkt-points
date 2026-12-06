package net.hwyz.iov.cloud.mkt.points.service.domain.service;

import net.hwyz.iov.cloud.mkt.points.service.common.enums.RuleStatus;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.SceneType;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsErrorCode;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsException;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsRule;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 规则匹配与上限校验测试（D-004 / AT-005）。
 *
 * @author hwyz_leo
 */
@DisplayName("积分规则 - 唯一启用匹配/停用拒绝/上限")
class PointsRuleMatcherTest {

    private static final Instant NOW = Instant.parse("2026-12-06T00:00:00Z");

    @Test
    @DisplayName("匹配启用且有效的唯一规则")
    void 匹配启用规则() {
        PointsRule rule = rule("R1", RuleStatus.ENABLED, null, null);
        assertEquals("R1", PointsRuleMatcher.match(List.of(rule), SceneType.EARN, "COMMUNITY_POST", NOW)
                .getRuleCode());
    }

    @Test
    @DisplayName("场景存在但规则停用时拒绝为 RULE_DISABLED")
    void 停用规则拒绝() {
        PointsRule rule = rule("R1", RuleStatus.DISABLED, null, null);

        PointsException exception = assertThrows(PointsException.class,
                () -> PointsRuleMatcher.match(List.of(rule), SceneType.EARN, "COMMUNITY_POST", NOW));

        assertEquals(PointsErrorCode.POINTS_RULE_DISABLED, exception.getErrorCode());
    }

    @Test
    @DisplayName("未配置场景拒绝为 RULE_NOT_FOUND")
    void 未配置规则拒绝() {
        PointsException exception = assertThrows(PointsException.class,
                () -> PointsRuleMatcher.match(List.of(), SceneType.EARN, "COMMUNITY_POST", NOW));

        assertEquals(PointsErrorCode.POINTS_RULE_NOT_FOUND, exception.getErrorCode());
    }

    @Test
    @DisplayName("不在有效期内的启用规则不匹配")
    void 有效期外不匹配() {
        PointsRule future = rule("R1", RuleStatus.ENABLED, NOW.plus(1, ChronoUnit.DAYS), null);

        PointsException exception = assertThrows(PointsException.class,
                () -> PointsRuleMatcher.match(List.of(future), SceneType.EARN, "COMMUNITY_POST", NOW));

        assertEquals(PointsErrorCode.POINTS_RULE_DISABLED, exception.getErrorCode());
    }

    @Test
    @DisplayName("单次上限超限拒绝")
    void 单次上限拒绝() {
        PointsRule rule = rule("R1", RuleStatus.ENABLED, null, null);
        rule.update("社区发帖", 10, 10L, 50L, null, null, null, null, null, RuleStatus.ENABLED,
                "ops", NOW);

        PointsException exception = assertThrows(PointsException.class, () -> rule.validateSingleLimit(11));

        assertEquals(PointsErrorCode.POINTS_LIMIT_EXCEEDED, exception.getErrorCode());
    }

    @Test
    @DisplayName("日/周/月周期上限各自独立校验")
    void 周期上限校验() {
        PointsRule rule = rule("R1", RuleStatus.ENABLED, null, null);
        rule.update("社区发帖", 10, 10L, 50L, 100L, 200L, null, null, null, RuleStatus.ENABLED,
                "ops", NOW);

        rule.validatePeriodLimits(40, 90, 190, 10);
        assertThrows(PointsException.class, () -> rule.validatePeriodLimits(50, 0, 0, 1));
        assertThrows(PointsException.class, () -> rule.validatePeriodLimits(0, 100, 0, 1));
        assertThrows(PointsException.class, () -> rule.validatePeriodLimits(0, 0, 200, 1));
    }

    private PointsRule rule(String code, RuleStatus status, Instant validFrom, Instant validTo) {
        return PointsRule.builder()
                .ruleCode(code)
                .ruleName("社区发帖")
                .sceneType(SceneType.EARN)
                .sceneValue("COMMUNITY_POST")
                .pointsValue(10)
                .status(status)
                .validFrom(validFrom)
                .validTo(validTo)
                .lockVersion(0)
                .createBy("system")
                .createTime(NOW)
                .modifyBy("system")
                .modifyTime(NOW)
                .build();
    }
}
