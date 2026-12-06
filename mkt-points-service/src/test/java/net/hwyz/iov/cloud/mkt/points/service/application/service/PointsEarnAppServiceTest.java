package net.hwyz.iov.cloud.mkt.points.service.application.service;

import net.hwyz.iov.cloud.mkt.points.service.application.dto.cmd.PointsEarnCmd;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsEarnResult;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.AccountStatus;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.LedgerDirection;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.PointsType;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.RuleStatus;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.SceneType;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsErrorCode;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsException;
import net.hwyz.iov.cloud.mkt.points.service.common.util.PointsCommandHash;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsAccount;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsEntry;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsLedger;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsRule;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsAccountRepository;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsEntryRepository;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsLedgerRepository;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsRuleRepository;
import net.hwyz.iov.cloud.mkt.points.service.infrastructure.config.PointsProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 积分获取应用服务测试（D-002 / AT-002）。
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("积分获取 - 事务编排/幂等/上限/冻结")
class PointsEarnAppServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-06T00:00:00Z");

    @Mock
    private PointsAccountRepository pointsAccountRepository;
    @Mock
    private PointsEntryRepository pointsEntryRepository;
    @Mock
    private PointsLedgerRepository pointsLedgerRepository;
    @Mock
    private PointsRuleRepository pointsRuleRepository;
    @Mock
    private PointsEventAppender pointsEventAppender;

    private PointsEarnAppService service;

    @BeforeEach
    void setUp() {
        service = new PointsEarnAppService(pointsAccountRepository, pointsEntryRepository,
                pointsLedgerRepository, pointsRuleRepository, pointsEventAppender,
                new PointsProperties(), Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    @DisplayName("获取成功：入账明细 + 账户 + EARN 流水 + 事件同事务编排")
    void 获取成功() {
        when(pointsLedgerRepository.findByRequestId(PointsType.POINTS, "R1")).thenReturn(Optional.empty());
        when(pointsRuleRepository.findByScene(SceneType.EARN, "COMMUNITY_POST"))
                .thenReturn(List.of(rule()));
        when(pointsLedgerRepository.sumPeriodAmount(any(), anyString(), any(), anyString(),
                any(), any())).thenReturn(0L);
        when(pointsAccountRepository.lockOrOpen(eq("U1"), eq(PointsType.POINTS), anyString(), any()))
                .thenReturn(account(AccountStatus.ENABLED));
        when(pointsAccountRepository.update(any(), eq(0))).thenReturn(1);

        PointsEarnResult result = service.earn(cmd());

        assertEquals(10, result.getAmount());
        assertEquals(10, result.getBalanceAfter());
        assertEquals(NOW.plusSeconds(365L * 86400), result.getExpireAt());
        assertNotNull(result.getLedgerId());
        assertNotNull(result.getEntryId());

        ArgumentCaptor<PointsEntry> entryCaptor = ArgumentCaptor.forClass(PointsEntry.class);
        verify(pointsEntryRepository).insert(entryCaptor.capture());
        assertEquals(10, entryCaptor.getValue().getRemainingAmount());
        assertEquals("R1", entryCaptor.getValue().getRequestId());

        ArgumentCaptor<PointsLedger> ledgerCaptor = ArgumentCaptor.forClass(PointsLedger.class);
        verify(pointsLedgerRepository).insert(ledgerCaptor.capture());
        assertEquals(LedgerDirection.EARN, ledgerCaptor.getValue().getDirection());
        assertEquals(10, ledgerCaptor.getValue().getBalanceAfter());
        verify(pointsEventAppender).append(eq("EARN"), eq("U1"), eq(PointsType.POINTS), eq(10L),
                eq(10L), eq("COMMUNITY_POST"), eq(null), eq(null), eq("R1"), anyString());
    }

    @Test
    @DisplayName("同一 requestId 重复调用返回首次结果，不重复入账")
    void 幂等重放() {
        PointsLedger ledger = ledger(PointsCommandHash.of("EARN", "U1", "POINTS", "COMMUNITY_POST",
                "10", ""));
        when(pointsLedgerRepository.findByRequestId(PointsType.POINTS, "R1"))
                .thenReturn(Optional.of(ledger));
        when(pointsEntryRepository.findByRequestId(PointsType.POINTS, "R1"))
                .thenReturn(Optional.of(entry()));

        PointsEarnResult result = service.earn(cmd());

        assertEquals(ledger.getLedgerId(), result.getLedgerId());
        assertEquals(entry().getEntryId(), result.getEntryId());
        verify(pointsRuleRepository, never()).findByScene(any(), anyString());
        verify(pointsAccountRepository, never()).lockOrOpen(anyString(), any(), anyString(), any());
    }

    @Test
    @DisplayName("同一 requestId 携带不同命令返回幂等冲突")
    void 幂等冲突() {
        PointsLedger ledger = ledger("different-hash");
        when(pointsLedgerRepository.findByRequestId(PointsType.POINTS, "R1"))
                .thenReturn(Optional.of(ledger));

        PointsException exception = assertThrows(PointsException.class, () -> service.earn(cmd()));

        assertEquals(PointsErrorCode.POINTS_IDEMPOTENCY_CONFLICT, exception.getErrorCode());
    }

    @Test
    @DisplayName("超过日上限拒绝且不落库")
    void 超过日上限() {
        when(pointsLedgerRepository.findByRequestId(PointsType.POINTS, "R1")).thenReturn(Optional.empty());
        when(pointsRuleRepository.findByScene(SceneType.EARN, "COMMUNITY_POST"))
                .thenReturn(List.of(rule()));
        when(pointsLedgerRepository.sumPeriodAmount(any(), anyString(), any(), anyString(),
                any(), any())).thenReturn(50L);

        PointsException exception = assertThrows(PointsException.class, () -> service.earn(cmd()));

        assertEquals(PointsErrorCode.POINTS_LIMIT_EXCEEDED, exception.getErrorCode());
        verify(pointsAccountRepository, never()).lockOrOpen(anyString(), any(), anyString(), any());
    }

    @Test
    @DisplayName("停用规则拒绝")
    void 停用规则拒绝() {
        when(pointsLedgerRepository.findByRequestId(PointsType.POINTS, "R1")).thenReturn(Optional.empty());
        PointsRule disabled = rule();
        disabled.changeStatus(RuleStatus.DISABLED, "ops", NOW);
        when(pointsRuleRepository.findByScene(SceneType.EARN, "COMMUNITY_POST"))
                .thenReturn(List.of(disabled));

        PointsException exception = assertThrows(PointsException.class, () -> service.earn(cmd()));

        assertEquals(PointsErrorCode.POINTS_RULE_DISABLED, exception.getErrorCode());
    }

    @Test
    @DisplayName("冻结账户拒绝获取")
    void 冻结账户拒绝() {
        when(pointsLedgerRepository.findByRequestId(PointsType.POINTS, "R1")).thenReturn(Optional.empty());
        when(pointsRuleRepository.findByScene(SceneType.EARN, "COMMUNITY_POST"))
                .thenReturn(List.of(rule()));
        when(pointsLedgerRepository.sumPeriodAmount(any(), anyString(), any(), anyString(),
                any(), any())).thenReturn(0L);
        when(pointsAccountRepository.lockOrOpen(eq("U1"), eq(PointsType.POINTS), anyString(), any()))
                .thenReturn(account(AccountStatus.FROZEN));

        PointsException exception = assertThrows(PointsException.class, () -> service.earn(cmd()));

        assertEquals(PointsErrorCode.POINTS_ACCOUNT_FROZEN, exception.getErrorCode());
        verify(pointsAccountRepository, never()).update(any(), eq(0));
    }

    @Test
    @DisplayName("金额非正拒绝")
    void 金额非正拒绝() {
        PointsEarnCmd cmd = cmd();
        cmd.setAmount(0L);
        assertThrows(PointsException.class, () -> service.earn(cmd));
    }

    private PointsEarnCmd cmd() {
        return PointsEarnCmd.builder()
                .userId("U1")
                .pointsType("POINTS")
                .sourceType("COMMUNITY_POST")
                .amount(10L)
                .requestId("R1")
                .build();
    }

    private PointsAccount account(AccountStatus status) {
        PointsAccount account = PointsAccount.open("U1", PointsType.POINTS, "system", NOW);
        if (status == AccountStatus.FROZEN) {
            account.changeStatus(AccountStatus.FROZEN, "ops", NOW);
        }
        return account;
    }

    private PointsRule rule() {
        return PointsRule.builder()
                .ruleCode("RULE_COMMUNITY_POST")
                .ruleName("社区发帖积分")
                .sceneType(SceneType.EARN)
                .sceneValue("COMMUNITY_POST")
                .pointsValue(10)
                .singleLimit(10L)
                .dailyLimit(50L)
                .status(RuleStatus.ENABLED)
                .lockVersion(0)
                .createBy("system")
                .createTime(NOW)
                .modifyBy("system")
                .modifyTime(NOW)
                .build();
    }

    private PointsLedger ledger(String commandHash) {
        return PointsLedger.builder()
                .ledgerId("PL1")
                .userId("U1")
                .pointsType(PointsType.POINTS)
                .direction(LedgerDirection.EARN)
                .amount(10)
                .balanceAfter(10)
                .sourceType("COMMUNITY_POST")
                .requestId("R1")
                .occurredAt(NOW)
                .commandHash(commandHash)
                .build();
    }

    private PointsEntry entry() {
        return PointsEntry.earn("PE1", "U1", PointsType.POINTS, "COMMUNITY_POST", 10,
                NOW.plusSeconds(365L * 86400), "R1", null, "system", NOW);
    }
}
