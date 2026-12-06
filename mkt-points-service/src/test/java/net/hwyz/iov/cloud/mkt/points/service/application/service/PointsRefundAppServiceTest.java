package net.hwyz.iov.cloud.mkt.points.service.application.service;

import net.hwyz.iov.cloud.mkt.points.service.application.dto.cmd.PointsRefundCmd;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsRefundResult;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.AccountStatus;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.EntryStatus;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.LedgerDirection;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.PointsType;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsErrorCode;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsException;
import net.hwyz.iov.cloud.mkt.points.service.common.util.PointsCommandHash;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsAccount;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsConsumeAllocation;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsEntry;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsLedger;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsAccountRepository;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsConsumeAllocationRepository;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsEntryRepository;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsLedgerRepository;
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
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 消耗撤销应用服务测试（D-003 / AT-003）。
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("消耗撤销 - 按分摊回补/过期不回补/幂等")
class PointsRefundAppServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-06T00:00:00Z");

    @Mock
    private PointsAccountRepository pointsAccountRepository;
    @Mock
    private PointsEntryRepository pointsEntryRepository;
    @Mock
    private PointsLedgerRepository pointsLedgerRepository;
    @Mock
    private PointsConsumeAllocationRepository pointsConsumeAllocationRepository;
    @Mock
    private PointsEventAppender pointsEventAppender;

    private PointsRefundAppService service;

    @BeforeEach
    void setUp() {
        service = new PointsRefundAppService(pointsAccountRepository, pointsEntryRepository,
                pointsLedgerRepository, pointsConsumeAllocationRepository, pointsEventAppender,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    @DisplayName("仅回补未过期明细，过期部分不补")
    void 回补未过期明细() {
        when(pointsLedgerRepository.findByRequestId(PointsType.POINTS, "RR1")).thenReturn(Optional.empty());
        when(pointsLedgerRepository.findByLedgerId("PL2")).thenReturn(Optional.of(originalLedger()));
        when(pointsAccountRepository.lockOrOpen(eq("U1"), eq(PointsType.POINTS), anyString(), any()))
                .thenReturn(account());
        when(pointsConsumeAllocationRepository.findByLedgerId("PL2")).thenReturn(List.of(
                allocation("PE1", 20),
                allocation("PE2", 10)));
        when(pointsEntryRepository.findByEntryId("PE1")).thenReturn(Optional.of(
                entry("PE1", 100, 20, NOW.plusSeconds(86400), EntryStatus.EXHAUSTED)));
        when(pointsEntryRepository.findByEntryId("PE2")).thenReturn(Optional.of(
                entry("PE2", 100, 10, NOW.minusSeconds(86400), EntryStatus.EXHAUSTED)));
        when(pointsEntryRepository.update(any())).thenReturn(1);
        when(pointsAccountRepository.update(any(), eq(0))).thenReturn(1);

        PointsRefundResult result = service.refund(cmd());

        assertEquals(20, result.getAmount());
        assertEquals(120, result.getBalanceAfter());
        ArgumentCaptor<PointsLedger> ledgerCaptor = ArgumentCaptor.forClass(PointsLedger.class);
        verify(pointsLedgerRepository).insert(ledgerCaptor.capture());
        assertEquals(LedgerDirection.CONSUME_REFUND, ledgerCaptor.getValue().getDirection());
        assertEquals("PL2", ledgerCaptor.getValue().getRefLedgerId());
        verify(pointsEntryRepository, never()).update(org.mockito.ArgumentMatchers.argThat(
                entry -> "PE2".equals(entry.getEntryId())));
    }

    @Test
    @DisplayName("同一 requestId 重复撤销返回首次结果")
    void 幂等重放() {
        PointsLedger refundLedger = PointsLedger.builder()
                .ledgerId("PL3").userId("U1").pointsType(PointsType.POINTS)
                .direction(LedgerDirection.CONSUME_REFUND).amount(20).balanceAfter(120)
                .requestId("RR1").refLedgerId("PL2").occurredAt(NOW)
                .commandHash(PointsCommandHash.of("CONSUME_REFUND", "U1", "POINTS", "PL2", ""))
                .build();
        when(pointsLedgerRepository.findByRequestId(PointsType.POINTS, "RR1"))
                .thenReturn(Optional.of(refundLedger));

        PointsRefundResult result = service.refund(cmd());

        assertEquals("PL3", result.getLedgerId());
        verify(pointsConsumeAllocationRepository, never()).findByLedgerId(anyString());
    }

    @Test
    @DisplayName("非消耗流水不可撤销")
    void 非消耗流水拒绝() {
        when(pointsLedgerRepository.findByRequestId(PointsType.POINTS, "RR1")).thenReturn(Optional.empty());
        PointsLedger earnLedger = PointsLedger.builder()
                .ledgerId("PL9").userId("U1").pointsType(PointsType.POINTS)
                .direction(LedgerDirection.EARN).amount(10).balanceAfter(10)
                .requestId("R9").occurredAt(NOW).commandHash("h").build();
        when(pointsLedgerRepository.findByLedgerId("PL2")).thenReturn(Optional.of(earnLedger));

        PointsException exception = assertThrows(PointsException.class, () -> service.refund(cmd()));

        assertEquals(PointsErrorCode.POINTS_INVALID_ARGUMENT, exception.getErrorCode());
    }

    private PointsRefundCmd cmd() {
        return PointsRefundCmd.builder()
                .ledgerId("PL2")
                .userId("U1")
                .pointsType("POINTS")
                .requestId("RR1")
                .reason("订单取消")
                .build();
    }

    private PointsLedger originalLedger() {
        return PointsLedger.builder()
                .ledgerId("PL2").userId("U1").pointsType(PointsType.POINTS)
                .direction(LedgerDirection.CONSUME).amount(30).balanceAfter(70)
                .consumeType("MALL_REDEEM").requestId("R2").occurredAt(NOW)
                .commandHash("h2").build();
    }

    private PointsAccount account() {
        return PointsAccount.builder()
                .id(1L).userId("U1").pointsType(PointsType.POINTS).balance(100)
                .totalEarned(100).totalConsumed(30).status(AccountStatus.ENABLED)
                .lockVersion(0).createBy("system").createTime(NOW)
                .modifyBy("system").modifyTime(NOW).build();
    }

    private PointsConsumeAllocation allocation(String entryId, long amount) {
        return PointsConsumeAllocation.builder()
                .ledgerId("PL2").entryId(entryId).amount(amount).createTime(NOW).build();
    }

    private PointsEntry entry(String entryId, long amount, long remaining, Instant expireAt,
                              EntryStatus status) {
        return PointsEntry.builder()
                .id(1L).entryId(entryId).userId("U1").pointsType(PointsType.POINTS)
                .sourceType("COMMUNITY_POST").amount(amount).remainingAmount(remaining)
                .expireAt(expireAt).requestId("RE-" + entryId).status(status)
                .createBy("system").createTime(NOW.minusSeconds(3600))
                .modifyBy("system").modifyTime(NOW.minusSeconds(60)).build();
    }
}
