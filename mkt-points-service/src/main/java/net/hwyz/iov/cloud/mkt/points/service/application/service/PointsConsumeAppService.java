package net.hwyz.iov.cloud.mkt.points.service.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.points.service.application.assembler.PointsAssembler;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.cmd.PointsConsumeCmd;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsConsumeResult;
import net.hwyz.iov.cloud.mkt.points.service.common.constant.PointsSystemConstants;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.LedgerDirection;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.PointsType;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.SceneType;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsErrorCode;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsException;
import net.hwyz.iov.cloud.mkt.points.service.common.util.PointsCommandHash;
import net.hwyz.iov.cloud.mkt.points.service.common.util.PointsGuard;
import net.hwyz.iov.cloud.mkt.points.service.common.util.PointsIdGenerator;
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
import net.hwyz.iov.cloud.mkt.points.service.domain.service.FifoAllocator;
import net.hwyz.iov.cloud.mkt.points.service.domain.service.PointsPeriods;
import net.hwyz.iov.cloud.mkt.points.service.domain.service.PointsRuleMatcher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 积分消耗应用服务（D-003）。
 * <p>
 * 账户行锁串行化同账户变动 → FIFO 逐笔扣减 → 余额与累计同事务更新 → 写 CONSUME 流水、消耗分摊与 Outbox；
 * 余额不足整体回滚，绝不部分扣减（AC-010 / AC-012）。
 *
 * @author hwyz_leo
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PointsConsumeAppService {

    private final PointsAccountRepository pointsAccountRepository;
    private final PointsEntryRepository pointsEntryRepository;
    private final PointsLedgerRepository pointsLedgerRepository;
    private final PointsRuleRepository pointsRuleRepository;
    private final PointsConsumeAllocationRepository pointsConsumeAllocationRepository;
    private final PointsEventAppender pointsEventAppender;
    private final Clock clock;

    /**
     * 积分消耗。
     *
     * @param cmd 消耗命令
     * @return 消耗结果
     */
    @Transactional(rollbackFor = Exception.class)
    public PointsConsumeResult consume(PointsConsumeCmd cmd) {
        String userId = PointsGuard.requireText(cmd.getUserId(), "userId");
        PointsType pointsType = requirePointsType(cmd.getPointsType());
        String consumeType = PointsGuard.requireText(cmd.getConsumeType(), "consumeType");
        long amount = PointsGuard.requirePositive(cmd.getAmount(), "amount");
        String requestId = PointsGuard.requireText(cmd.getRequestId(), "requestId");
        String bizId = PointsGuard.optionalText(cmd.getBizId(), "bizId");
        String commandHash = PointsCommandHash.of("CONSUME", userId, pointsType.name(), consumeType,
                String.valueOf(amount), bizId);

        Optional<PointsLedger> existing = pointsLedgerRepository.findByRequestId(pointsType, requestId);
        if (existing.isPresent()) {
            return replay(existing.get(), commandHash);
        }

        Instant now = clock.instant();
        PointsRule rule = PointsRuleMatcher.match(
                pointsRuleRepository.findByScene(SceneType.CONSUME, consumeType),
                SceneType.CONSUME, consumeType, now);
        rule.validateSingleLimit(amount);
        PointsPeriods.Windows windows = PointsPeriods.of(now);
        long daily = pointsLedgerRepository.sumPeriodAmount(pointsType, userId, LedgerDirection.CONSUME,
                consumeType, windows.dayStart(), windows.endExclusive());
        long weekly = pointsLedgerRepository.sumPeriodAmount(pointsType, userId, LedgerDirection.CONSUME,
                consumeType, windows.weekStart(), windows.endExclusive());
        long monthly = pointsLedgerRepository.sumPeriodAmount(pointsType, userId, LedgerDirection.CONSUME,
                consumeType, windows.monthStart(), windows.endExclusive());
        rule.validatePeriodLimits(daily, weekly, monthly, amount);

        PointsAccount account = pointsAccountRepository.lockOrOpen(userId, pointsType,
                PointsSystemConstants.SYSTEM_OPERATOR, now);
        account.ensureEnabled();
        if (account.getBalance() < amount) {
            throw new PointsException(PointsErrorCode.POINTS_INSUFFICIENT_BALANCE);
        }
        int expectedVersion = account.getLockVersion();

        List<PointsEntry> entries = pointsEntryRepository.lockAllocatable(userId, pointsType, now);
        List<FifoAllocator.Allocation> plan = FifoAllocator.plan(entries, amount, now);
        for (FifoAllocator.Allocation allocation : plan) {
            PointsEntry entry = allocation.entry();
            entry.allocate(allocation.amount(), PointsSystemConstants.SYSTEM_OPERATOR, now);
            if (pointsEntryRepository.update(entry) == 0) {
                throw new PointsException(PointsErrorCode.POINTS_TEMPORARILY_UNAVAILABLE,
                        "入账明细更新失败");
            }
        }

        account.deduct(amount, PointsSystemConstants.SYSTEM_OPERATOR, now);
        if (pointsAccountRepository.update(account, expectedVersion) == 0) {
            throw new PointsException(PointsErrorCode.POINTS_VERSION_CONFLICT);
        }
        account.markUpdated();

        PointsLedger ledger = PointsLedger.builder()
                .ledgerId(PointsIdGenerator.ledgerId())
                .userId(userId)
                .pointsType(pointsType)
                .direction(LedgerDirection.CONSUME)
                .amount(amount)
                .balanceAfter(account.getBalance())
                .consumeType(consumeType)
                .bizId(bizId)
                .requestId(requestId)
                .operator(PointsSystemConstants.SYSTEM_OPERATOR)
                .occurredAt(now)
                .commandHash(commandHash)
                .build();
        pointsLedgerRepository.insert(ledger);

        List<PointsConsumeAllocation> allocations = new ArrayList<>(plan.size());
        for (FifoAllocator.Allocation allocation : plan) {
            allocations.add(PointsConsumeAllocation.builder()
                    .ledgerId(ledger.getLedgerId())
                    .entryId(allocation.entry().getEntryId())
                    .amount(allocation.amount())
                    .createTime(now)
                    .build());
        }
        pointsConsumeAllocationRepository.insertAll(allocations);

        pointsEventAppender.append(LedgerDirection.CONSUME.name(), userId, pointsType, amount,
                account.getBalance(), null, consumeType, bizId, requestId, ledger.getLedgerId());
        log.info("积分消耗成功: userId={}, pointsType={}, consumeType={}, amount={}, balanceAfter={}, ledgerId={}",
                userId, pointsType, consumeType, amount, account.getBalance(), ledger.getLedgerId());
        return PointsAssembler.toConsumeResult(ledger);
    }

    private PointsConsumeResult replay(PointsLedger ledger, String commandHash) {
        if (!commandHash.equals(ledger.getCommandHash())) {
            throw new PointsException(PointsErrorCode.POINTS_IDEMPOTENCY_CONFLICT);
        }
        return PointsAssembler.toConsumeResult(ledger);
    }

    private PointsType requirePointsType(String value) {
        PointsType pointsType = PointsType.parse(value);
        if (pointsType == null) {
            throw PointsException.invalidArgument("pointsType 不合法");
        }
        return pointsType;
    }
}
