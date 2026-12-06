package net.hwyz.iov.cloud.mkt.points.service.it;

import com.baomidou.mybatisplus.autoconfigure.MybatisPlusAutoConfiguration;
import com.baomidou.mybatisplus.autoconfigure.MybatisPlusLanguageDriverAutoConfiguration;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import net.hwyz.iov.cloud.framework.mysql.config.MyBatisMetaObjectHandler;
import net.hwyz.iov.cloud.framework.mysql.config.MyBatisPlusConfig;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.cmd.PointsAdjustCmd;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.cmd.PointsConsumeCmd;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.cmd.PointsEarnCmd;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.cmd.PointsRefundCmd;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsAccountResult;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsAdjustResult;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsConsumeResult;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsEarnResult;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsExpireResult;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsLedgerResult;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsRefundResult;
import net.hwyz.iov.cloud.mkt.points.service.application.service.PointsAccountQueryAppService;
import net.hwyz.iov.cloud.mkt.points.service.application.service.PointsAdjustAppService;
import net.hwyz.iov.cloud.mkt.points.service.application.service.PointsConsumeAppService;
import net.hwyz.iov.cloud.mkt.points.service.application.service.PointsEarnAppService;
import net.hwyz.iov.cloud.mkt.points.service.application.service.PointsExpireAppService;
import net.hwyz.iov.cloud.mkt.points.service.application.service.PointsLedgerQueryAppService;
import net.hwyz.iov.cloud.mkt.points.service.application.service.PointsRefundAppService;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.LedgerDirection;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsErrorCode;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsException;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsLedgerSearchCriteria;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.flyway.FlywayAutoConfiguration;
import org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.JdbcTemplateAutoConfiguration;
import org.springframework.boot.autoconfigure.transaction.TransactionAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 积分服务真实 MySQL 集成测试（MKT-POINTS-DSN-CR-001 AT-001～AT-008）。
 * <p>
 * 执行方式（需要本地或 CI MySQL，默认 db_points_it）：
 * <pre>
 * mvn test -Dit.mysql.password=&lt;password&gt; [-Dit.mysql.username=root] \
 *          [-Dit.mysql.host=127.0.0.1] [-Dit.mysql.db=db_points_it]
 * </pre>
 * 未提供密码时显式跳过（不伪造通过）。使用真实事务与真实并发，覆盖唯一键开户、
 * 幂等、FIFO、余额不足回滚、并发不超扣、撤销回补、到期清算幂等与 Outbox 一致性。
 * AT-009（菜单权限与前端页面）属 EDD-MPT/MPT-UI 交付物，不在本服务 IT 内伪造。
 *
 * @author hwyz_leo
 */
@EnabledIfSystemProperty(named = "it.mysql.password", matches = ".+")
@SpringBootTest(classes = PointsFlowIT.TestApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = {
                "spring.cloud.nacos.config.enabled=false",
                "spring.cloud.nacos.discovery.enabled=false",
                "spring.datasource.url=jdbc:mysql://${it.mysql.host:127.0.0.1}:3306/${it.mysql.db:db_points_it}"
                        + "?useUnicode=true&characterEncoding=utf8&allowMultiQueries=true"
                        + "&allowPublicKeyRetrieval=true&useSSL=false&connectionTimeZone=UTC"
                        + "&forceConnectionTimeZoneToSession=true&preserveInstants=true",
                "spring.datasource.username=${it.mysql.username:root}",
                "spring.datasource.password=${it.mysql.password:}",
                "spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver",
                "spring.flyway.enabled=true",
                "spring.flyway.locations=classpath:db/migration",
                "spring.flyway.baseline-on-migrate=true",
                "spring.flyway.baseline-version=0",
                "spring.flyway.table=flyway_schema_history",
                "spring.flyway.validate-on-migrate=true",
                "iov.web.jackson.zone-id=UTC",
                "iov.mysql.mapper-validation.mode=fail",
                "mybatis-plus.mapper-locations=classpath*:mappers/*.xml",
                "points.expire.scheduler-enabled=false",
                "points.outbox.relay.enabled=false",
                "iov.kafka.topic-provisioning.enabled=false"
        })
class PointsFlowIT {

    private static final String USER = "IT_USER";
    private static final String EARN_SCENE = "COMMUNITY_POST";
    private static final String CONSUME_SCENE = "MALL_REDEEM";

    @Autowired
    private PointsEarnAppService pointsEarnAppService;
    @Autowired
    private PointsConsumeAppService pointsConsumeAppService;
    @Autowired
    private PointsRefundAppService pointsRefundAppService;
    @Autowired
    private PointsAdjustAppService pointsAdjustAppService;
    @Autowired
    private PointsExpireAppService pointsExpireAppService;
    @Autowired
    private PointsAccountQueryAppService pointsAccountQueryAppService;
    @Autowired
    private PointsLedgerQueryAppService pointsLedgerQueryAppService;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void resetData() {
        jdbcTemplate.update("DELETE FROM points_consume_allocation");
        jdbcTemplate.update("DELETE FROM points_ledger");
        jdbcTemplate.update("DELETE FROM points_entry");
        jdbcTemplate.update("DELETE FROM points_account");
        jdbcTemplate.update("DELETE FROM points_operation");
        jdbcTemplate.update("DELETE FROM points_outbox");
        jdbcTemplate.update("DELETE FROM points_rule");
        jdbcTemplate.update("INSERT INTO points_rule (rule_code, rule_name, scene_type, scene_value, "
                + "points_value, single_limit, daily_limit, weekly_limit, monthly_limit, valid_days, "
                + "status, lock_version, create_by, create_time, modify_by, modify_time) "
                + "VALUES ('IT_RULE_EARN', 'IT 发帖', 'EARN', ?, 10, 10, 50, NULL, NULL, NULL, "
                + "'ENABLED', 0, 'it', UTC_TIMESTAMP(3), 'it', UTC_TIMESTAMP(3))", EARN_SCENE);
        jdbcTemplate.update("INSERT INTO points_rule (rule_code, rule_name, scene_type, scene_value, "
                + "points_value, single_limit, daily_limit, weekly_limit, monthly_limit, valid_days, "
                + "status, lock_version, create_by, create_time, modify_by, modify_time) "
                + "VALUES ('IT_RULE_CONSUME', 'IT 兑换', 'CONSUME', ?, 1, 999999, NULL, NULL, NULL, NULL, "
                + "'ENABLED', 0, 'it', UTC_TIMESTAMP(3), 'it', UTC_TIMESTAMP(3))", CONSUME_SCENE);
    }

    @Test
    @DisplayName("AT-001 惰性开户、维度完整、余额派生")
    void at001账户开户与维度() {
        assertThrows(PointsException.class, () -> pointsAccountQueryAppService.balance(USER, "POINTS"));

        PointsEarnResult earn = pointsEarnAppService.earn(earnCmd(10, requestId(), "BIZ-1"));

        PointsAccountResult account = pointsAccountQueryAppService.balance(USER, "POINTS");
        assertEquals(10, account.getBalance());
        assertEquals("POINTS", account.getPointsType());
        assertEquals("ENABLED", account.getStatus());
        assertEquals(10, account.getTotalEarned());
        assertEquals(0, account.getTotalConsumed());
        assertNotNull(earn.getEntryId());

        assertEquals(1, count("SELECT COUNT(*) FROM points_account WHERE user_id = ?", USER));
    }

    @Test
    @DisplayName("AT-001 并发开户不重复（唯一键兜底）")
    void at001并发开户唯一() throws Exception {
        int threads = 4;
        CyclicBarrier barrier = new CyclicBarrier(threads);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            List<Callable<PointsEarnResult>> tasks = java.util.stream.IntStream.range(0, threads)
                    .mapToObj(i -> (Callable<PointsEarnResult>) () -> {
                        barrier.await(10, TimeUnit.SECONDS);
                        return pointsEarnAppService.earn(earnCmd(10, "CONC-OPEN-" + i, null));
                    })
                    .toList();
            List<Future<PointsEarnResult>> futures = pool.invokeAll(tasks);
            for (Future<PointsEarnResult> future : futures) {
                assertNotNull(future.get(20, TimeUnit.SECONDS));
            }
        } finally {
            pool.shutdownNow();
        }
        assertEquals(1, count("SELECT COUNT(*) FROM points_account WHERE user_id = ?", USER));
        assertEquals(40, pointsAccountQueryAppService.balance(USER, "POINTS").getBalance());
    }

    @Test
    @DisplayName("AT-002 获取入账、幂等、幂等冲突、流水与 Outbox 一致")
    void at002获取入账与幂等() {
        String requestId = requestId();
        PointsEarnResult first = pointsEarnAppService.earn(earnCmd(10, requestId, "BIZ-1"));
        PointsEarnResult replay = pointsEarnAppService.earn(earnCmd(10, requestId, "BIZ-1"));

        assertEquals(first.getLedgerId(), replay.getLedgerId());
        assertEquals(10, pointsAccountQueryAppService.balance(USER, "POINTS").getBalance());
        assertEquals(1, count("SELECT COUNT(*) FROM points_ledger WHERE request_id = ?", requestId));
        assertEquals(1, count("SELECT COUNT(*) FROM points_outbox WHERE aggregate_id = ?",
                USER + ":POINTS"));

        PointsException conflict = assertThrows(PointsException.class,
                () -> pointsEarnAppService.earn(earnCmd(99, requestId, "BIZ-1")));
        assertEquals(PointsErrorCode.POINTS_IDEMPOTENCY_CONFLICT, conflict.getErrorCode());
    }

    @Test
    @DisplayName("AT-002 超过单次日上限拒绝且整体回滚")
    void at002超过上限拒绝() {
        pointsEarnAppService.earn(earnCmd(10, requestId(), "D1"));
        pointsEarnAppService.earn(earnCmd(10, requestId(), "D2"));
        pointsEarnAppService.earn(earnCmd(10, requestId(), "D3"));
        pointsEarnAppService.earn(earnCmd(10, requestId(), "D4"));
        pointsEarnAppService.earn(earnCmd(10, requestId(), "D5"));

        PointsException exception = assertThrows(PointsException.class,
                () -> pointsEarnAppService.earn(earnCmd(10, requestId(), "D6")));

        assertEquals(PointsErrorCode.POINTS_LIMIT_EXCEEDED, exception.getErrorCode());
        assertEquals(50, pointsAccountQueryAppService.balance(USER, "POINTS").getBalance());
        assertEquals(5, count("SELECT COUNT(*) FROM points_ledger WHERE direction = 'EARN'"));

        PointsException single = assertThrows(PointsException.class,
                () -> pointsEarnAppService.earn(earnCmd(11, requestId(), "D7")));
        assertEquals(PointsErrorCode.POINTS_LIMIT_EXCEEDED, single.getErrorCode());
    }

    @Test
    @DisplayName("AT-003 FIFO 扣减、余额不足不部分扣减、撤销回补")
    void at003消耗与撤销() {
        PointsEarnResult first = pointsEarnAppService.earn(earnCmd(10, requestId(), "F1"));
        PointsEarnResult second = pointsEarnAppService.earn(earnCmd(10, requestId(), "F2"));
        jdbcTemplate.update("UPDATE points_entry SET expire_at = UTC_TIMESTAMP(3) + INTERVAL 1 DAY "
                + "WHERE entry_id = ?", first.getEntryId());
        jdbcTemplate.update("UPDATE points_entry SET expire_at = UTC_TIMESTAMP(3) + INTERVAL 30 DAY "
                + "WHERE entry_id = ?", second.getEntryId());

        PointsConsumeResult consume = pointsConsumeAppService.consume(consumeCmd(15, requestId()));
        assertEquals(5, consume.getBalanceAfter());
        assertEquals(0, remaining(first.getEntryId()));
        assertEquals(5, remaining(second.getEntryId()));

        PointsException insufficient = assertThrows(PointsException.class,
                () -> pointsConsumeAppService.consume(consumeCmd(6, requestId())));
        assertEquals(PointsErrorCode.POINTS_INSUFFICIENT_BALANCE, insufficient.getErrorCode());
        assertEquals(5, pointsAccountQueryAppService.balance(USER, "POINTS").getBalance());

        PointsRefundCmd refundCmd = PointsRefundCmd.builder()
                .ledgerId(consume.getLedgerId())
                .userId(USER)
                .pointsType("POINTS")
                .requestId(requestId())
                .reason("订单取消")
                .build();
        PointsRefundResult refund = pointsRefundAppService.refund(refundCmd);
        assertEquals(15, refund.getAmount());
        assertEquals(20, refund.getBalanceAfter());
        assertEquals(10, remaining(first.getEntryId()));
        assertEquals(10, remaining(second.getEntryId()));
        assertEquals(1, count("SELECT COUNT(*) FROM points_ledger WHERE direction = 'CONSUME_REFUND'"));

        PointsRefundResult replayRefund = pointsRefundAppService.refund(refundCmd);
        assertEquals(refund.getLedgerId(), replayRefund.getLedgerId());
    }

    @Test
    @DisplayName("AT-003 并发消耗不超扣：一成功一余额不足")
    void at003并发消耗不超扣() throws Exception {
        pointsEarnAppService.earn(earnCmd(10, requestId(), "C1"));
        pointsEarnAppService.earn(earnCmd(10, requestId(), "C2"));
        pointsEarnAppService.earn(earnCmd(10, requestId(), "C3"));
        pointsEarnAppService.earn(earnCmd(10, requestId(), "C4"));
        pointsEarnAppService.earn(earnCmd(10, requestId(), "C5"));

        CyclicBarrier barrier = new CyclicBarrier(2);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Callable<Boolean> first = () -> {
                barrier.await(10, TimeUnit.SECONDS);
                return tryConsume(30);
            };
            Callable<Boolean> second = () -> {
                barrier.await(10, TimeUnit.SECONDS);
                return tryConsume(30);
            };
            List<Future<Boolean>> futures = pool.invokeAll(List.of(first, second));
            int success = 0;
            for (Future<Boolean> future : futures) {
                if (future.get(20, TimeUnit.SECONDS)) {
                    success++;
                }
            }
            assertEquals(1, success, "并发消耗只允许一笔成功");
        } finally {
            pool.shutdownNow();
        }
        assertEquals(20, pointsAccountQueryAppService.balance(USER, "POINTS").getBalance());
        assertEquals(20, count("SELECT COALESCE(SUM(remaining_amount), 0) FROM points_entry "
                + "WHERE user_id = ?", USER));
    }

    @Test
    @DisplayName("AT-004 流水不可变、物理分页与 requestId 对账")
    void at004流水分页对账() {
        String requestId = requestId();
        pointsEarnAppService.earn(earnCmd(10, requestId, "P1"));
        pointsEarnAppService.earn(earnCmd(10, requestId(), "P2"));

        PageHelper.startPage(1, 1);
        List<PointsLedgerResult> page;
        try {
            page = pointsLedgerQueryAppService.search(
                    PointsLedgerSearchCriteria.builder().userId(USER).build());
        } finally {
            PageHelper.clearPage();
        }
        assertInstanceOf(Page.class, page);
        assertEquals(2, ((Page<?>) page).getTotal());
        assertEquals(1, page.size());

        List<PointsLedgerResult> byRequest = pointsLedgerQueryAppService.search(
                PointsLedgerSearchCriteria.builder().userId(USER).requestId(requestId).build());
        assertEquals(1, byRequest.size());
        assertEquals("EARN", byRequest.get(0).getDirection());
        assertEquals(10, byRequest.get(0).getBalanceAfter());
    }

    @Test
    @DisplayName("AT-005 规则停用后拒绝获取")
    void at005规则停用拒绝() {
        jdbcTemplate.update("UPDATE points_rule SET status = 'DISABLED' WHERE rule_code = 'IT_RULE_EARN'");

        PointsException exception = assertThrows(PointsException.class,
                () -> pointsEarnAppService.earn(earnCmd(10, requestId(), "S1")));

        assertEquals(PointsErrorCode.POINTS_RULE_DISABLED, exception.getErrorCode());
    }

    @Test
    @DisplayName("AT-006 到期清算清零、幂等、账户余额同步")
    void at006到期清算幂等() {
        PointsEarnResult first = pointsEarnAppService.earn(earnCmd(10, requestId(), "E1"));
        pointsEarnAppService.earn(earnCmd(10, requestId(), "E2"));
        jdbcTemplate.update("UPDATE points_entry SET expire_at = UTC_TIMESTAMP(3) - INTERVAL 1 DAY "
                + "WHERE entry_id = ?", first.getEntryId());

        PointsExpireResult run1 = pointsExpireAppService.expireBatch(200, "system");
        assertEquals(1, run1.getExpiredEntries());
        assertEquals(10, run1.getExpiredAmount());
        assertEquals(10, pointsAccountQueryAppService.balance(USER, "POINTS").getBalance());
        assertEquals(0, remaining(first.getEntryId()));
        assertEquals(1, count("SELECT COUNT(*) FROM points_ledger WHERE direction = 'EXPIRE'"));

        PointsExpireResult run2 = pointsExpireAppService.expireBatch(200, "system");
        assertEquals(0, run2.getExpiredEntries());
        assertEquals(0, run2.getExpiredAmount());
        assertEquals(10, pointsAccountQueryAppService.balance(USER, "POINTS").getBalance());
        assertEquals(1, count("SELECT COUNT(*) FROM points_ledger WHERE direction = 'EXPIRE'"));
    }

    @Test
    @DisplayName("AT-007 人工发放/扣减与操作留痕，扣减不得为负")
    void at007人工调整与审计() {
        PointsAdjustResult grant = pointsAdjustAppService.adjust(adjustCmd("ADJUST_GRANT", 100, "A1"));
        assertEquals(100, grant.getBalanceAfter());
        assertEquals(1, count("SELECT COUNT(*) FROM points_operation WHERE action = 'ADJUST_GRANT'"));

        PointsAdjustResult deduct = pointsAdjustAppService.adjust(adjustCmd("ADJUST_DEDUCT", 40, "A2"));
        assertEquals(60, deduct.getBalanceAfter());
        assertEquals(60, pointsAccountQueryAppService.balance(USER, "POINTS").getBalance());

        PointsException exception = assertThrows(PointsException.class,
                () -> pointsAdjustAppService.adjust(adjustCmd("ADJUST_DEDUCT", 61, "A3")));
        assertEquals(PointsErrorCode.POINTS_INSUFFICIENT_BALANCE, exception.getErrorCode());
        assertEquals(60, pointsAccountQueryAppService.balance(USER, "POINTS").getBalance());
        assertEquals(2, count("SELECT COUNT(*) FROM points_operation WHERE action LIKE 'ADJUST_%'"));
    }

    @Test
    @DisplayName("AT-008 同步接口落库后 Outbox 必有事件，事件与流水同事实")
    void at008事件与流水一致() {
        PointsEarnResult earn = pointsEarnAppService.earn(earnCmd(10, requestId(), "O1"));

        String payload = jdbcTemplate.queryForObject(
                "SELECT payload FROM points_outbox WHERE aggregate_id = ?", String.class,
                USER + ":POINTS");
        assertNotNull(payload);
        assertTrue(payload.contains(earn.getLedgerId()));
        assertTrue(payload.contains("\"eventType\":\"EARN\""));
        assertTrue(payload.contains("\"schemaVersion\":\"v1\""));
        assertEquals(1, count("SELECT COUNT(*) FROM points_ledger WHERE ledger_id = ?",
                earn.getLedgerId()));
    }

    private PointsEarnCmd earnCmd(long amount, String requestId, String bizId) {
        return PointsEarnCmd.builder()
                .userId(USER)
                .pointsType("POINTS")
                .sourceType(EARN_SCENE)
                .amount(amount)
                .requestId(requestId)
                .bizId(bizId)
                .build();
    }

    private PointsConsumeCmd consumeCmd(long amount, String requestId) {
        return PointsConsumeCmd.builder()
                .userId(USER)
                .pointsType("POINTS")
                .consumeType(CONSUME_SCENE)
                .amount(amount)
                .requestId(requestId)
                .build();
    }

    private PointsAdjustCmd adjustCmd(String action, long amount, String requestId) {
        return PointsAdjustCmd.builder()
                .userId(USER)
                .pointsType("POINTS")
                .action(action)
                .amount(amount)
                .requestId(requestId)
                .reason("集成测试")
                .operator("it")
                .build();
    }

    private boolean tryConsume(long amount) {
        try {
            pointsConsumeAppService.consume(consumeCmd(amount, requestId()));
            return true;
        } catch (PointsException e) {
            return false;
        }
    }

    private long remaining(String entryId) {
        Long value = jdbcTemplate.queryForObject(
                "SELECT remaining_amount FROM points_entry WHERE entry_id = ?", Long.class, entryId);
        return value == null ? 0 : value;
    }

    private int count(String sql, Object... args) {
        Integer value = jdbcTemplate.queryForObject(sql, Integer.class, args);
        return value == null ? 0 : value;
    }

    private String requestId() {
        return "IT-" + UUID.randomUUID();
    }

    @SpringBootConfiguration
    @ImportAutoConfiguration({
            DataSourceAutoConfiguration.class,
            DataSourceTransactionManagerAutoConfiguration.class,
            JdbcTemplateAutoConfiguration.class,
            TransactionAutoConfiguration.class,
            MybatisPlusAutoConfiguration.class,
            MybatisPlusLanguageDriverAutoConfiguration.class,
            FlywayAutoConfiguration.class,
            JacksonAutoConfiguration.class,
            com.github.pagehelper.autoconfigure.PageHelperAutoConfiguration.class
    })
    @ComponentScan(basePackages = "net.hwyz.iov.cloud.mkt.points.service",
            excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE,
                    classes = net.hwyz.iov.cloud.mkt.points.service.PointsApplication.class))
    @Import({MyBatisPlusConfig.class, MyBatisMetaObjectHandler.class})
    @MapperScan("net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.mapper")
    static class TestApplication {
    }
}
