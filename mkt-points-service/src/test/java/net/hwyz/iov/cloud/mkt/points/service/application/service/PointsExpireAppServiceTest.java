package net.hwyz.iov.cloud.mkt.points.service.application.service;

import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsExpireResult;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.AccountStatus;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.LedgerDirection;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.PointsType;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsAccount;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsEntry;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsLedger;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsAccountRepository;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsEntryRepository;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsLedgerRepository;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsOperationRepository;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 到期清算应用服务测试（D-005 / AT-006）。
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("到期清算 - 清零/幂等跳过/账户余额同步")
class PointsExpireAppServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-06T00:00:00Z");

    @Mock
    private PointsAccountRepository pointsAccountRepository;
    @Mock
    private PointsEntryRepository pointsEntryRepository;
    @Mock
    private PointsLedgerRepository pointsLedgerRepository;
    @Mock
    private PointsOperationRepository pointsOperationRepository;
    @Mock
    private PointsEventAppender pointsEventAppender;

    private PointsExpireAppService service;

    @BeforeEach
    void setUp() {
        service = new PointsExpireAppService(pointsAccountRepository, pointsEntryRepository,
                pointsLedgerRepository, pointsOperationRepository, pointsEventAppender,
                new PointsProperties(), Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    @DisplayName("已存在 EXPIRE 流水的明细跳过，其余清零并写流水")
    void 幂等跳过已清算明细() {
        PointsEntry entry1 = expiredEntry("PE1", 10);
        PointsEntry entry2 = expiredEntry("PE2", 40);
        when(pointsEntryRepository.lockExpired(any(), eq(200))).thenReturn(List.of(entry1, entry2));
        when(pointsLedgerRepository.findByRequestId(PointsType.POINTS, "EXPIRE:PE1"))
                .thenReturn(Optional.of(existingExpireLedger()));
        when(pointsLedgerRepository.findByRequestId(PointsType.POINTS, "EXPIRE:PE2"))
                .thenReturn(Optional.empty());
        when(pointsAccountRepository.lockOrOpen(eq("U1"), eq(PointsType.POINTS), anyString(), any()))
                .thenReturn(account());
        when(pointsEntryRepository.update(any())).thenReturn(1);
        when(pointsAccountRepository.update(any(), eq(0))).thenReturn(1);

        PointsExpireResult result = service.expireBatch(200, "system");

        assertEquals(2, result.getScannedEntries());
        assertEquals(1, result.getExpiredEntries());
        assertEquals(40, result.getExpiredAmount());

        ArgumentCaptor<PointsLedger> ledgerCaptor = ArgumentCaptor.forClass(PointsLedger.class);
        verify(pointsLedgerRepository).insert(ledgerCaptor.capture());
        assertEquals(LedgerDirection.EXPIRE, ledgerCaptor.getValue().getDirection());
        assertEquals("EXPIRE:PE2", ledgerCaptor.getValue().getRequestId());
        verify(pointsEntryRepository, never()).update(entry1);
    }

    @Test
    @DisplayName("无到期明细时直接返回空结果")
    void 无到期明细() {
        when(pointsEntryRepository.lockExpired(any(), eq(200))).thenReturn(List.of());

        PointsExpireResult result = service.expireBatch(200, "system");

        assertEquals(0, result.getScannedEntries());
        assertEquals(0, result.getExpiredEntries());
        verify(pointsAccountRepository, never()).lockOrOpen(anyString(), any(), anyString(), any());
    }

    private PointsEntry expiredEntry(String entryId, long remaining) {
        return PointsEntry.builder()
                .id(1L).entryId(entryId).userId("U1").pointsType(PointsType.POINTS)
                .sourceType("COMMUNITY_POST").amount(remaining).remainingAmount(remaining)
                .expireAt(NOW.minusSeconds(60)).requestId("RE-" + entryId)
                .status(net.hwyz.iov.cloud.mkt.points.service.common.enums.EntryStatus.ACTIVE)
                .createBy("system").createTime(NOW.minusSeconds(3600))
                .modifyBy("system").modifyTime(NOW.minusSeconds(3600)).build();
    }

    private PointsLedger existingExpireLedger() {
        return PointsLedger.builder()
                .ledgerId("PLX").userId("U1").pointsType(PointsType.POINTS)
                .direction(LedgerDirection.EXPIRE).amount(10).balanceAfter(30)
                .requestId("EXPIRE:PE1").occurredAt(NOW.minusSeconds(30))
                .commandHash("h").build();
    }

    private PointsAccount account() {
        return PointsAccount.builder()
                .id(1L).userId("U1").pointsType(PointsType.POINTS).balance(50)
                .totalEarned(50).totalConsumed(0).status(AccountStatus.ENABLED)
                .lockVersion(0).createBy("system").createTime(NOW)
                .modifyBy("system").modifyTime(NOW).build();
    }
}
