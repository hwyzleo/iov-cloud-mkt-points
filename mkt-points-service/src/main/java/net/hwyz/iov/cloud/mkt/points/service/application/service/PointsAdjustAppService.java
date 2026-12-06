package net.hwyz.iov.cloud.mkt.points.service.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.points.service.application.assembler.PointsAssembler;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.cmd.PointsAdjustCmd;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsAdjustResult;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.LedgerDirection;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.PointsOperationActions;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.PointsType;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsErrorCode;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsException;
import net.hwyz.iov.cloud.mkt.points.service.common.util.PointsCommandHash;
import net.hwyz.iov.cloud.mkt.points.service.common.util.PointsGuard;
import net.hwyz.iov.cloud.mkt.points.service.common.util.PointsIdGenerator;
import net.hwyz.iov.cloud.mkt.points.service.common.util.TraceContext;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsAccount;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsConsumeAllocation;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsEntry;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsLedger;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsOperation;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsAccountRepository;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsConsumeAllocationRepository;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsEntryRepository;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsLedgerRepository;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsOperationRepository;
import net.hwyz.iov.cloud.mkt.points.service.domain.service.FifoAllocator;
import net.hwyz.iov.cloud.mkt.points.service.domain.service.PointsExpiryPolicy;
import net.hwyz.iov.cloud.mkt.points.service.infrastructure.config.PointsProperties;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 人工调整应用服务（D-006）。
 * <p>
 * 发放写入带有效期的入账明细；扣减同样按 FIFO 扣减明细，保证「余额 = 有效明细剩余」不变量；
 * 每次调整都写流水与操作留痕，幂等键冲突显式拒绝。
 *
 * @author hwyz_leo
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PointsAdjustAppService {

    private final PointsAccountRepository pointsAccountRepository;
    private final PointsEntryRepository pointsEntryRepository;
    private final PointsLedgerRepository pointsLedgerRepository;
    private final PointsConsumeAllocationRepository pointsConsumeAllocationRepository;
    private final PointsOperationRepository pointsOperationRepository;
    private final PointsEventAppender pointsEventAppender;
    private final PointsProperties pointsProperties;
    private final Clock clock;

    /**
     * 人工发放/扣减。
     *
     * @param cmd 调整命令
     * @return 调整结果
     */
    @Transactional(rollbackFor = Exception.class)
    public PointsAdjustResult adjust(PointsAdjustCmd cmd) {
        String userId = PointsGuard.requireText(cmd.getUserId(), "userId");
        PointsType pointsType = requirePointsType(cmd.getPointsType());
        LedgerDirection action = parseAction(cmd.getAction());
        long amount = PointsGuard.requirePositive(cmd.getAmount(), "amount");
        String requestId = PointsGuard.requireText(cmd.getRequestId(), "requestId");
        String bizId = PointsGuard.optionalText(cmd.getBizId(), "bizId");
        String reason = PointsGuard.requireText(cmd.getReason(), "reason");
        String operator = PointsGuard.requireText(cmd.getOperator(), "operator");
        String commandHash = PointsCommandHash.of(action.name(), userId, pointsType.name(),
                String.valueOf(amount), bizId);

        Optional<PointsLedger> existing = pointsLedgerRepository.findByRequestId(pointsType, requestId);
        if (existing.isPresent()) {
            return replay(existing.get(), commandHash);
        }

        Instant now = clock.instant();
        PointsAccount account = pointsAccountRepository.lockOrOpen(userId, pointsType, operator, now);
        int expectedVersion = account.getLockVersion();
        PointsEntry entry = null;
        if (action == LedgerDirection.ADJUST_GRANT) {
            account.grant(amount, operator, now);
            if (pointsAccountRepository.update(account, expectedVersion) == 0) {
                throw new PointsException(PointsErrorCode.POINTS_VERSION_CONFLICT);
            }
            account.markUpdated();
            Instant expireAt = PointsExpiryPolicy.computeExpireAt(null, now,
                    pointsProperties.getDefaultValidDays());
            entry = PointsEntry.earn(PointsIdGenerator.entryId(), userId, pointsType, action.name(), amount,
                    expireAt, requestId, bizId, operator, now);
            pointsEntryRepository.insert(entry);
        } else {
            account.ensureEnabled();
            if (account.getBalance() < amount) {
                throw new PointsException(PointsErrorCode.POINTS_INSUFFICIENT_BALANCE);
            }
            List<PointsEntry> entries = pointsEntryRepository.lockAllocatable(userId, pointsType, now);
            List<FifoAllocator.Allocation> plan = FifoAllocator.plan(entries, amount, now);
            for (FifoAllocator.Allocation allocation : plan) {
                PointsEntry target = allocation.entry();
                target.allocate(allocation.amount(), operator, now);
                if (pointsEntryRepository.update(target) == 0) {
                    throw new PointsException(PointsErrorCode.POINTS_TEMPORARILY_UNAVAILABLE,
                            "入账明细更新失败");
                }
            }
            account.deduct(amount, operator, now);
            if (pointsAccountRepository.update(account, expectedVersion) == 0) {
                throw new PointsException(PointsErrorCode.POINTS_VERSION_CONFLICT);
            }
            account.markUpdated();
            PointsLedger ledger = buildLedger(action, userId, pointsType, amount, account.getBalance(),
                    bizId, requestId, operator, now, reason, commandHash);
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
            pointsOperationRepository.insert(operation(PointsOperationActions.ADJUST_DEDUCT, userId, pointsType,
                    operator, now, requestId, reason));
            pointsEventAppender.append(action.name(), userId, pointsType, amount, account.getBalance(),
                    null, null, bizId, requestId, ledger.getLedgerId());
            log.info("人工扣减成功: userId={}, amount={}, balanceAfter={}, operator={}, ledgerId={}",
                    userId, amount, account.getBalance(), operator, ledger.getLedgerId());
            return PointsAssembler.toAdjustResult(ledger, null);
        }

        PointsLedger ledger = buildLedger(action, userId, pointsType, amount, account.getBalance(),
                bizId, requestId, operator, now, reason, commandHash);
        pointsLedgerRepository.insert(ledger);
        pointsOperationRepository.insert(operation(PointsOperationActions.ADJUST_GRANT, userId, pointsType,
                operator, now, requestId, reason));
        pointsEventAppender.append(action.name(), userId, pointsType, amount, account.getBalance(),
                action.name(), null, bizId, requestId, ledger.getLedgerId());
        log.info("人工发放成功: userId={}, amount={}, balanceAfter={}, operator={}, ledgerId={}",
                userId, amount, account.getBalance(), operator, ledger.getLedgerId());
        return PointsAssembler.toAdjustResult(ledger, entry);
    }

    private PointsLedger buildLedger(LedgerDirection action, String userId, PointsType pointsType, long amount,
                                     long balanceAfter, String bizId, String requestId, String operator,
                                     Instant now, String reason, String commandHash) {
        return PointsLedger.builder()
                .ledgerId(PointsIdGenerator.ledgerId())
                .userId(userId)
                .pointsType(pointsType)
                .direction(action)
                .amount(amount)
                .balanceAfter(balanceAfter)
                .sourceType(action == LedgerDirection.ADJUST_GRANT ? action.name() : null)
                .bizId(bizId)
                .requestId(requestId)
                .operator(operator)
                .occurredAt(now)
                .remark(reason)
                .commandHash(commandHash)
                .build();
    }

    private PointsOperation operation(String action, String userId, PointsType pointsType, String operator,
                                      Instant now, String requestId, String reason) {
        return PointsOperation.builder()
                .operationId(PointsIdGenerator.operationId())
                .action(action)
                .objectType(PointsOperationActions.OBJECT_ACCOUNT)
                .objectId(userId + ":" + pointsType.name())
                .operator(operator)
                .operatedAt(now)
                .result(PointsOperationActions.RESULT_SUCCESS)
                .requestId(requestId)
                .traceId(TraceContext.currentTraceId())
                .remark(reason)
                .build();
    }

    private PointsAdjustResult replay(PointsLedger ledger, String commandHash) {
        if (!commandHash.equals(ledger.getCommandHash())) {
            throw new PointsException(PointsErrorCode.POINTS_IDEMPOTENCY_CONFLICT);
        }
        PointsEntry entry = ledger.getDirection() == LedgerDirection.ADJUST_GRANT
                ? pointsEntryRepository.findByRequestId(ledger.getPointsType(), ledger.getRequestId()).orElse(null)
                : null;
        return PointsAssembler.toAdjustResult(ledger, entry);
    }

    private LedgerDirection parseAction(String value) {
        LedgerDirection direction = LedgerDirection.parse(value);
        if (direction != LedgerDirection.ADJUST_GRANT && direction != LedgerDirection.ADJUST_DEDUCT) {
            throw PointsException.invalidArgument("action 仅允许 ADJUST_GRANT / ADJUST_DEDUCT");
        }
        return direction;
    }

    private PointsType requirePointsType(String value) {
        PointsType pointsType = PointsType.parse(value);
        if (pointsType == null) {
            throw PointsException.invalidArgument("pointsType 不合法");
        }
        return pointsType;
    }
}
