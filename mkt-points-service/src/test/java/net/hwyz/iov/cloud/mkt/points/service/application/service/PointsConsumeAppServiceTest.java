package net.hwyz.iov.cloud.mkt.points.service.application.service;

import net.hwyz.iov.cloud.mkt.points.service.application.dto.cmd.PointsConsumeCmd;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsConsumeResult;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.AccountStatus;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.LedgerDirection;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.PointsType;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.RuleStatus;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.SceneType;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsErrorCode;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsException;
import net.hwyz.iov.cloud.mkt.points.service.common.util.PointsCommandHash;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsAccount;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsConsumeAllocation;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsEntry;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsLedger;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsRule;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsAccountRepository;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsConsumeAllocationRepository;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsEntryRepository;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsLedgerRepository;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsRuleRepository;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 积分消耗应用服务测试（D-003 / AT-003）。
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("积分消耗 - FIFO/不足整体拒绝/冻结/幂等")
class PointsConsumeAppServiceTest {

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
    private PointsConsumeAllocationRepository pointsConsumeAllocationRepository;
    @Mock
    private PointsEventAppender pointsEventAppender;

    private PointsConsumeAppService service;

    @BeforeEach
    void setUp() {
        service = new PointsConsumeAppService(pointsAccountRepository, pointsEntryRepository,
                pointsLedgerRepository, pointsRuleRepository, pointsConsumeAllocationRepository,
                pointsEventAppender, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    @DisplayName("FIFO 跨笔扣减并写消耗分摊")
    void fifo扣减() {
        when(pointsLedgerRepository.findByRequestId(PointsType.POINTS, "R2")).thenReturn(Optional.empty());
        when(pointsRuleRepository.findByScene(SceneType.CONSUME, "MALL_REDEEM"))
                .thenReturn(List.of(rule()));
        when(pointsLedgerRepository.sumPeriodAmount(any(), anyString(), any(), anyString(),
                any(), any())).thenReturn(0L);
        when(pointsAccountRepository.lockOrOpen(eq("U1"), eq(PointsType.POINTS), anyString(), any()))
                .thenReturn(account(100, AccountStatus.ENABLED));
        when(pointsEntryRepository.lockAllocatable(eq("U1"), eq(PointsType.POINTS), any()))
                .thenReturn(List.of(entry("PE1", 30, 10), entry("PE2", 70, 100)));
        when(pointsEntryRepository.update(any())).thenReturn(1);
        when(pointsAccountRepository.update(any(), eq(0))).thenReturn(1);

        PointsConsumeResult result = service.consume(cmd());

        assertEquals(50, result.getAmount());
        assertEquals(50, result.getBalanceAfter());

        ArgumentCaptor<List<PointsConsumeAllocation>> allocationCaptor = ArgumentCaptor.forClass(List.class);
        verify(pointsConsumeAllocationRepository).insertAll(allocationCaptor.capture());
        assertEquals(2, allocationCaptor.getValue().size());
        assertEquals(30, allocationCaptor.getValue().get(0).getAmount());
        assertEquals(20, allocationCaptor.getValue().get(1).getAmount());
        verify(pointsEventAppender).append(eq("CONSUME"), eq("U1"), eq(PointsType.POINTS), eq(50L),
                eq(50L), eq(null), eq("MALL_REDEEM"), eq(null), eq("R2"), anyString());
    }

    @Test
    @DisplayName("余额不足整体拒绝，不部分扣减")
    void 余额不足() {
        when(pointsLedgerRepository.findByRequestId(PointsType.POINTS, "R2")).thenReturn(Optional.empty());
        when(pointsRuleRepository.findByScene(SceneType.CONSUME, "MALL_REDEEM"))
                .thenReturn(List.of(rule()));
        when(pointsLedgerRepository.sumPeriodAmount(any(), anyString(), any(), anyString(),
                any(), any())).thenReturn(0L);
        when(pointsAccountRepository.lockOrOpen(eq("U1"), eq(PointsType.POINTS), anyString(), any()))
                .thenReturn(account(10, AccountStatus.ENABLED));

        PointsException exception = assertThrows(PointsException.class, () -> service.consume(cmd()));

        assertEquals(PointsErrorCode.POINTS_INSUFFICIENT_BALANCE, exception.getErrorCode());
        verify(pointsEntryRepository, never()).lockAllocatable(anyString(), any(), any());
        verify(pointsAccountRepository, never()).update(any(), anyInt());
    }

    @Test
    @DisplayName("冻结账户拒绝消耗")
    void 冻结拒绝() {
        when(pointsLedgerRepository.findByRequestId(PointsType.POINTS, "R2")).thenReturn(Optional.empty());
        when(pointsRuleRepository.findByScene(SceneType.CONSUME, "MALL_REDEEM"))
                .thenReturn(List.of(rule()));
        when(pointsLedgerRepository.sumPeriodAmount(any(), anyString(), any(), anyString(),
                any(), any())).thenReturn(0L);
        when(pointsAccountRepository.lockOrOpen(eq("U1"), eq(PointsType.POINTS), anyString(), any()))
                .thenReturn(account(100, AccountStatus.FROZEN));

        PointsException exception = assertThrows(PointsException.class, () -> service.consume(cmd()));

        assertEquals(PointsErrorCode.POINTS_ACCOUNT_FROZEN, exception.getErrorCode());
    }

    @Test
    @DisplayName("同一 requestId 重复调用返回首次结果")
    void 幂等重放() {
        PointsLedger ledger = PointsLedger.builder()
                .ledgerId("PL2")
                .userId("U1")
                .pointsType(PointsType.POINTS)
                .direction(LedgerDirection.CONSUME)
                .amount(50)
                .balanceAfter(50)
                .consumeType("MALL_REDEEM")
                .requestId("R2")
                .occurredAt(NOW)
                .commandHash(PointsCommandHash.of("CONSUME", "U1", "POINTS", "MALL_REDEEM", "50", ""))
                .build();
        when(pointsLedgerRepository.findByRequestId(PointsType.POINTS, "R2"))
                .thenReturn(Optional.of(ledger));

        PointsConsumeResult result = service.consume(cmd());

        assertEquals("PL2", result.getLedgerId());
        verify(pointsEntryRepository, never()).lockAllocatable(anyString(), any(), any());
    }

    private PointsConsumeCmd cmd() {
        return PointsConsumeCmd.builder()
                .userId("U1")
                .pointsType("POINTS")
                .consumeType("MALL_REDEEM")
                .amount(50L)
                .requestId("R2")
                .build();
    }

    private PointsAccount account(long balance, AccountStatus status) {
        return PointsAccount.builder()
                .id(1L)
                .userId("U1")
                .pointsType(PointsType.POINTS)
                .balance(balance)
                .totalEarned(balance)
                .totalConsumed(0)
                .status(status)
                .lockVersion(0)
                .createBy("system")
                .createTime(NOW)
                .modifyBy("system")
                .modifyTime(NOW)
                .build();
    }

    private PointsEntry entry(String entryId, long amount, long days) {
        return PointsEntry.earn(entryId, "U1", PointsType.POINTS, "COMMUNITY_POST", amount,
                NOW.plusSeconds(days * 86400), "RE-" + entryId, null, "system",
                NOW.minusSeconds(60));
    }

    private PointsRule rule() {
        return PointsRule.builder()
                .ruleCode("RULE_MALL_REDEEM")
                .ruleName("积分商城兑换")
                .sceneType(SceneType.CONSUME)
                .sceneValue("MALL_REDEEM")
                .pointsValue(1)
                .singleLimit(999999L)
                .status(RuleStatus.ENABLED)
                .lockVersion(0)
                .createBy("system")
                .createTime(NOW)
                .modifyBy("system")
                .modifyTime(NOW)
                .build();
    }
}
