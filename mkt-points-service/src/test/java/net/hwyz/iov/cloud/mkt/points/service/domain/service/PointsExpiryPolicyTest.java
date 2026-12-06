package net.hwyz.iov.cloud.mkt.points.service.domain.service;

import net.hwyz.iov.cloud.mkt.points.service.common.enums.RuleStatus;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.SceneType;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsException;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsEntry;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsRule;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 滚动有效期策略测试（D-005 / AT-006）。
 *
 * @author hwyz_leo
 */
@DisplayName("积分生命周期 - 有效期计算/到期判定")
class PointsExpiryPolicyTest {

    private static final Instant NOW = Instant.parse("2026-12-06T00:00:00Z");

    @Test
    @DisplayName("规则未配置有效期时使用全局默认")
    void 使用全局默认有效期() {
        PointsRule rule = rule(null);
        assertEquals(NOW.plus(365, ChronoUnit.DAYS),
                PointsExpiryPolicy.computeExpireAt(rule, NOW, 365));
    }

    @Test
    @DisplayName("规则配置的有效期覆盖全局默认")
    void 规则覆盖全局默认() {
        PointsRule rule = rule(30);
        assertEquals(NOW.plus(30, ChronoUnit.DAYS),
                PointsExpiryPolicy.computeExpireAt(rule, NOW, 365));
    }

    @Test
    @DisplayName("人工发放无规则时使用全局默认")
    void 无规则使用全局默认() {
        assertEquals(NOW.plus(10, ChronoUnit.DAYS), PointsExpiryPolicy.computeExpireAt(null, NOW, 10));
    }

    @Test
    @DisplayName("默认有效期非法时拒绝")
    void 默认有效期非法() {
        assertThrows(PointsException.class, () -> PointsExpiryPolicy.computeExpireAt(null, NOW, 0));
    }

    @Test
    @DisplayName("到期边界：等于服务端时间即视为到期")
    void 到期边界() {
        PointsEntry entry = PointsEntry.earn("PE1", "U1",
                net.hwyz.iov.cloud.mkt.points.service.common.enums.PointsType.POINTS, "EARN", 10,
                NOW, "R1", null, "system", NOW.minus(1, ChronoUnit.DAYS));

        assertTrue(PointsExpiryPolicy.expired(entry, NOW));
        assertFalse(PointsExpiryPolicy.expired(entry, NOW.minus(1, ChronoUnit.SECONDS)));
    }

    private PointsRule rule(Integer validDays) {
        return PointsRule.builder()
                .ruleCode("R1")
                .ruleName("社区发帖")
                .sceneType(SceneType.EARN)
                .sceneValue("COMMUNITY_POST")
                .pointsValue(10)
                .validDays(validDays)
                .status(RuleStatus.ENABLED)
                .lockVersion(0)
                .createBy("system")
                .createTime(NOW)
                .modifyBy("system")
                .modifyTime(NOW)
                .build();
    }
}
