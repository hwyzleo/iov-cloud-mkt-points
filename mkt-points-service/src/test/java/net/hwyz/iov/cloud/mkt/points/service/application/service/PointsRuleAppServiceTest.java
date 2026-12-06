package net.hwyz.iov.cloud.mkt.points.service.application.service;

import net.hwyz.iov.cloud.mkt.points.service.application.dto.cmd.PointsRuleCmd;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsRuleResult;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.RuleStatus;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.SceneType;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsErrorCode;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsException;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsRule;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsOperationRepository;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsRuleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 积分规则应用服务测试（D-004 / AT-005）。
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("积分规则 - 编码唯一/场景唯一启用/乐观锁")
class PointsRuleAppServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-06T00:00:00Z");

    @Mock
    private PointsRuleRepository pointsRuleRepository;
    @Mock
    private PointsOperationRepository pointsOperationRepository;

    private PointsRuleAppService service;

    @BeforeEach
    void setUp() {
        service = new PointsRuleAppService(pointsRuleRepository, pointsOperationRepository,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    @DisplayName("规则编码重复拒绝")
    void 编码重复拒绝() {
        when(pointsRuleRepository.findByRuleCode("RULE_X")).thenReturn(Optional.of(rule(RuleStatus.ENABLED)));

        PointsException exception = assertThrows(PointsException.class, () -> service.create(cmd("RULE_X")));

        assertEquals(PointsErrorCode.POINTS_RULE_CONFLICT, exception.getErrorCode());
    }

    @Test
    @DisplayName("同场景已有启用规则时拒绝启用新规则")
    void 场景启用冲突() {
        when(pointsRuleRepository.findByRuleCode("RULE_X")).thenReturn(Optional.empty());
        when(pointsRuleRepository.findActiveByScene(eq(SceneType.EARN), eq("COMMUNITY_POST"), any()))
                .thenReturn(Optional.of(rule("RULE_OTHER", RuleStatus.ENABLED)));

        PointsRuleCmd cmd = cmd("RULE_X");
        cmd.setStatus("ENABLED");
        PointsException exception = assertThrows(PointsException.class, () -> service.create(cmd));

        assertEquals(PointsErrorCode.POINTS_RULE_CONFLICT, exception.getErrorCode());
    }

    @Test
    @DisplayName("新建规则默认停用并留痕")
    void 新建默认停用() {
        when(pointsRuleRepository.findByRuleCode("RULE_X")).thenReturn(Optional.empty());

        PointsRuleResult result = service.create(cmd("RULE_X"));

        assertEquals("DISABLED", result.getStatus());
        assertEquals("RULE_X", result.getRuleCode());
        verify(pointsOperationRepository).insert(any());
    }

    @Test
    @DisplayName("乐观锁版本冲突返回版本冲突错误码")
    void 乐观锁冲突() {
        PointsRule existing = rule(RuleStatus.DISABLED);
        when(pointsRuleRepository.findByRuleCode("RULE_X")).thenReturn(Optional.of(existing));
        when(pointsRuleRepository.update(any(), eq(5))).thenReturn(0);

        PointsRuleCmd cmd = cmd("RULE_X");
        cmd.setExpectedLockVersion(5);
        PointsException exception = assertThrows(PointsException.class, () -> service.update(cmd));

        assertEquals(PointsErrorCode.POINTS_VERSION_CONFLICT, exception.getErrorCode());
    }

    @Test
    @DisplayName("启用时检查场景唯一启用")
    void 启用时检查冲突() {
        PointsRule existing = rule(RuleStatus.DISABLED);
        when(pointsRuleRepository.findByRuleCode("RULE_X")).thenReturn(Optional.of(existing));
        when(pointsRuleRepository.findActiveByScene(eq(SceneType.EARN), eq("COMMUNITY_POST"), any()))
                .thenReturn(Optional.of(rule("RULE_OTHER", RuleStatus.ENABLED)));

        PointsException exception = assertThrows(PointsException.class,
                () -> service.changeStatus("RULE_X", "ENABLED", 0, "ops"));

        assertEquals(PointsErrorCode.POINTS_RULE_CONFLICT, exception.getErrorCode());
    }

    private PointsRuleCmd cmd(String ruleCode) {
        return PointsRuleCmd.builder()
                .ruleCode(ruleCode)
                .ruleName("规则")
                .sceneType("EARN")
                .sceneValue("COMMUNITY_POST")
                .pointsValue(10L)
                .singleLimit(10L)
                .operator("ops")
                .build();
    }

    private PointsRule rule(RuleStatus status) {
        return rule("RULE_X", status);
    }

    private PointsRule rule(String ruleCode, RuleStatus status) {
        return PointsRule.builder()
                .id(1L)
                .ruleCode(ruleCode)
                .ruleName("规则")
                .sceneType(SceneType.EARN)
                .sceneValue("COMMUNITY_POST")
                .pointsValue(10)
                .status(status)
                .lockVersion(0)
                .createBy("system")
                .createTime(NOW)
                .modifyBy("system")
                .modifyTime(NOW)
                .build();
    }
}
