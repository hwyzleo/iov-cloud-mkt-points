package net.hwyz.iov.cloud.mkt.points.service.domain.service;

import net.hwyz.iov.cloud.mkt.points.service.common.enums.PointsType;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsErrorCode;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsException;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsEntry;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * FIFO 扣减规划测试（MKT-POINTS-DSN-CR-001 D-003 / AT-003）。
 *
 * @author hwyz_leo
 */
@DisplayName("FIFO 扣减 - 先到期先扣/过期跳过/不足整体拒绝")
class FifoAllocatorTest {

    private static final String USER = "U1";
    private static final Instant NOW = Instant.parse("2026-12-06T00:00:00Z");

    @Test
    @DisplayName("跨多笔明细按到期时间顺序分摊")
    void 跨多笔按先到期先扣() {
        PointsEntry early = entry("PE1", 30, NOW.plus(10, ChronoUnit.DAYS));
        PointsEntry late = entry("PE2", 20, NOW.plus(100, ChronoUnit.DAYS));

        List<FifoAllocator.Allocation> plan = FifoAllocator.plan(List.of(early, late), 40, NOW);

        assertEquals(2, plan.size());
        assertEquals("PE1", plan.get(0).entry().getEntryId());
        assertEquals(30, plan.get(0).amount());
        assertEquals("PE2", plan.get(1).entry().getEntryId());
        assertEquals(10, plan.get(1).amount());
    }

    @Test
    @DisplayName("已过期明细不参与扣减")
    void 跳过过期明细() {
        PointsEntry expired = PointsEntry.builder()
                .entryId("PE_EXPIRED").userId(USER).pointsType(PointsType.POINTS).sourceType("EARN")
                .amount(100).remainingAmount(100).expireAt(NOW.minus(1, ChronoUnit.SECONDS))
                .requestId("R0").status(net.hwyz.iov.cloud.mkt.points.service.common.enums.EntryStatus.ACTIVE)
                .createBy("system").createTime(NOW).modifyBy("system").modifyTime(NOW)
                .build();
        PointsEntry valid = entry("PE2", 50, NOW.plus(1, ChronoUnit.DAYS));

        List<FifoAllocator.Allocation> plan = FifoAllocator.plan(List.of(expired, valid), 10, NOW);

        assertEquals(1, plan.size());
        assertEquals("PE2", plan.get(0).entry().getEntryId());
    }

    @Test
    @DisplayName("可用余额不足时整体拒绝，不返回部分分摊")
    void 余额不足整体拒绝() {
        PointsEntry entry = entry("PE1", 10, NOW.plus(1, ChronoUnit.DAYS));

        PointsException exception = assertThrows(PointsException.class,
                () -> FifoAllocator.plan(List.of(entry), 11, NOW));

        assertEquals(PointsErrorCode.POINTS_INSUFFICIENT_BALANCE, exception.getErrorCode());
    }

    @Test
    @DisplayName("非正数量拒绝")
    void 非正数量拒绝() {
        assertThrows(PointsException.class, () -> FifoAllocator.plan(List.of(), 0, NOW));
    }

    private PointsEntry entry(String entryId, long amount, Instant expireAt) {
        return PointsEntry.earn(entryId, USER, PointsType.POINTS, "EARN", amount, expireAt,
                "R-" + entryId, null, "system", NOW.minus(1, ChronoUnit.DAYS));
    }
}
