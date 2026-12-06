package net.hwyz.iov.cloud.mkt.points.service.domain.model;

import net.hwyz.iov.cloud.mkt.points.service.common.enums.AccountStatus;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.PointsType;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsErrorCode;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 账户聚合行为测试（D-001 / AT-001）。
 *
 * @author hwyz_leo
 */
@DisplayName("积分账户 - 惰性开户/派生更新/冻结/余额非负")
class PointsAccountDomainTest {

    private static final Instant NOW = Instant.parse("2026-12-06T00:00:00Z");

    @Test
    @DisplayName("惰性开户默认余额 0、状态 ENABLED、维度完整")
    void 惰性开户() {
        PointsAccount account = PointsAccount.open("U1", PointsType.POINTS, "system", NOW);

        assertEquals(0, account.getBalance());
        assertEquals(0, account.getTotalEarned());
        assertEquals(0, account.getTotalConsumed());
        assertEquals(AccountStatus.ENABLED, account.getStatus());
        assertEquals(PointsType.POINTS, account.getPointsType());
        assertEquals(0, account.getLockVersion());
    }

    @Test
    @DisplayName("获取同时增加余额与累计获取")
    void 获取派生更新() {
        PointsAccount account = PointsAccount.open("U1", PointsType.POINTS, "system", NOW);

        account.grant(100, "system", NOW);
        account.grant(50, "system", NOW);

        assertEquals(150, account.getBalance());
        assertEquals(150, account.getTotalEarned());
        assertEquals(0, account.getTotalConsumed());
    }

    @Test
    @DisplayName("消耗同时减少余额并增加累计消耗")
    void 消耗派生更新() {
        PointsAccount account = PointsAccount.open("U1", PointsType.POINTS, "system", NOW);
        account.grant(100, "system", NOW);

        account.deduct(30, "system", NOW);

        assertEquals(70, account.getBalance());
        assertEquals(100, account.getTotalEarned());
        assertEquals(30, account.getTotalConsumed());
    }

    @Test
    @DisplayName("余额不足拒绝扣减，余额不变")
    void 余额不足拒绝() {
        PointsAccount account = PointsAccount.open("U1", PointsType.POINTS, "system", NOW);
        account.grant(10, "system", NOW);

        PointsException exception = assertThrows(PointsException.class,
                () -> account.deduct(11, "system", NOW));

        assertEquals(PointsErrorCode.POINTS_INSUFFICIENT_BALANCE, exception.getErrorCode());
        assertEquals(10, account.getBalance());
    }

    @Test
    @DisplayName("冻结账户拒绝获取与扣减")
    void 冻结拒绝变动() {
        PointsAccount account = PointsAccount.open("U1", PointsType.POINTS, "system", NOW);
        account.changeStatus(AccountStatus.FROZEN, "ops", NOW);

        assertThrows(PointsException.class, () -> account.grant(10, "system", NOW));
        assertThrows(PointsException.class, () -> account.deduct(1, "system", NOW));
        assertEquals(0, account.getBalance());
    }

    @Test
    @DisplayName("到期清零只减余额，不计入累计消耗")
    void 到期清零不增加累计消耗() {
        PointsAccount account = PointsAccount.open("U1", PointsType.POINTS, "system", NOW);
        account.grant(100, "system", NOW);

        account.decreaseForExpire(40, "system", NOW);

        assertEquals(60, account.getBalance());
        assertEquals(0, account.getTotalConsumed());
    }

    @Test
    @DisplayName("撤销回补增加余额并回冲净累计消耗")
    void 撤销回补() {
        PointsAccount account = PointsAccount.open("U1", PointsType.POINTS, "system", NOW);
        account.grant(100, "system", NOW);
        account.deduct(30, "system", NOW);

        account.refund(20, "system", NOW);

        assertEquals(90, account.getBalance());
        assertEquals(10, account.getTotalConsumed());
    }

    @Test
    @DisplayName("重复设置同一状态保持幂等")
    void 状态幂等() {
        PointsAccount account = PointsAccount.open("U1", PointsType.POINTS, "system", NOW);
        account.changeStatus(AccountStatus.FROZEN, "ops", NOW);
        account.changeStatus(AccountStatus.FROZEN, "ops", NOW);

        assertEquals(AccountStatus.FROZEN, account.getStatus());
    }
}
