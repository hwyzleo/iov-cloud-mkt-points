package net.hwyz.iov.cloud.mkt.points.service.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.points.service.application.assembler.PointsAssembler;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.cmd.PointsRefundCmd;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsRefundResult;
import net.hwyz.iov.cloud.mkt.points.service.common.constant.PointsSystemConstants;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.LedgerDirection;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.PointsType;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsErrorCode;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsException;
import net.hwyz.iov.cloud.mkt.points.service.common.util.PointsCommandHash;
import net.hwyz.iov.cloud.mkt.points.service.common.util.PointsGuard;
import net.hwyz.iov.cloud.mkt.points.service.common.util.PointsIdGenerator;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsAccount;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsConsumeAllocation;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsEntry;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsLedger;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsAccountRepository;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsConsumeAllocationRepository;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsEntryRepository;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsLedgerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * 消耗撤销应用服务（D-003）。
 * <p>
 * 按原消耗流水的分摊记录逐笔回补对应入账明细；已到期明细不回补（滚动有效期语义）；
 * 回补与 CONSUME_REFUND 流水、Outbox 同事务，重复调用凭 requestId 幂等（AC-013）。
 *
 * @author hwyz_leo
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PointsRefundAppService {

    private final PointsAccountRepository pointsAccountRepository;
    private final PointsEntryRepository pointsEntryRepository;
    private final PointsLedgerRepository pointsLedgerRepository;
    private final PointsConsumeAllocationRepository pointsConsumeAllocationRepository;
    private final PointsEventAppender pointsEventAppender;
    private final Clock clock;

    /**
     * 消耗撤销。
     *
     * @param cmd 撤销命令
     * @return 撤销结果
     */
    @Transactional(rollbackFor = Exception.class)
    public PointsRefundResult refund(PointsRefundCmd cmd) {
        String ledgerId = PointsGuard.requireText(cmd.getLedgerId(), "ledgerId");
        String userId = PointsGuard.requireText(cmd.getUserId(), "userId");
        PointsType pointsType = requirePointsType(cmd.getPointsType());
        String requestId = PointsGuard.requireText(cmd.getRequestId(), "requestId");
        String bizId = PointsGuard.optionalText(cmd.getBizId(), "bizId");
        String reason = PointsGuard.optionalText(cmd.getReason(), "reason");
        String commandHash = PointsCommandHash.of("CONSUME_REFUND", userId, pointsType.name(), ledgerId, bizId);

        Optional<PointsLedger> existing = pointsLedgerRepository.findByRequestId(pointsType, requestId);
        if (existing.isPresent()) {
            return replay(existing.get(), commandHash);
        }

        PointsLedger original = pointsLedgerRepository.findByLedgerId(ledgerId)
                .orElseThrow(() -> PointsException.invalidArgument("原消耗流水不存在"));
        if (original.getDirection() != LedgerDirection.CONSUME) {
            throw PointsException.invalidArgument("只能对消耗流水发起撤销");
        }
        if (!original.getUserId().equals(userId) || original.getPointsType() != pointsType) {
            throw PointsException.invalidArgument("撤销账户与原消耗流水不一致");
        }

        Instant now = clock.instant();
        String operator = PointsSystemConstants.SYSTEM_OPERATOR;
        PointsAccount account = pointsAccountRepository.lockOrOpen(userId, pointsType, operator, now);
        int expectedVersion = account.getLockVersion();

        List<PointsConsumeAllocation> allocations = pointsConsumeAllocationRepository.findByLedgerId(ledgerId);
        long restored = 0;
        for (PointsConsumeAllocation allocation : allocations) {
            Optional<PointsEntry> entryOptional = pointsEntryRepository.findByEntryId(allocation.getEntryId());
            if (entryOptional.isEmpty()) {
                throw new PointsException(PointsErrorCode.POINTS_TEMPORARILY_UNAVAILABLE,
                        "消耗分摊对应的入账明细缺失");
            }
            PointsEntry entry = entryOptional.get();
            if (!entry.getExpireAt().isAfter(now)) {
                // 已到期明细不回补：由到期清算负责清零（AC-014）
                continue;
            }
            entry.restore(allocation.getAmount(), operator, now);
            if (pointsEntryRepository.update(entry) == 0) {
                throw new PointsException(PointsErrorCode.POINTS_TEMPORARILY_UNAVAILABLE,
                        "入账明细回补失败");
            }
            restored += allocation.getAmount();
        }

        account.refund(restored, operator, now);
        if (pointsAccountRepository.update(account, expectedVersion) == 0) {
            throw new PointsException(PointsErrorCode.POINTS_VERSION_CONFLICT);
        }
        account.markUpdated();

        PointsLedger ledger = PointsLedger.builder()
                .ledgerId(PointsIdGenerator.ledgerId())
                .userId(userId)
                .pointsType(pointsType)
                .direction(LedgerDirection.CONSUME_REFUND)
                .amount(restored)
                .balanceAfter(account.getBalance())
                .sourceType(original.getSourceType())
                .consumeType(original.getConsumeType())
                .bizId(bizId)
                .requestId(requestId)
                .refLedgerId(ledgerId)
                .operator(operator)
                .occurredAt(now)
                .remark(reason)
                .commandHash(commandHash)
                .build();
        pointsLedgerRepository.insert(ledger);
        pointsEventAppender.append(LedgerDirection.CONSUME_REFUND.name(), userId, pointsType, restored,
                account.getBalance(), original.getSourceType(), original.getConsumeType(), bizId, requestId,
                ledger.getLedgerId());
        log.info("消耗撤销成功: userId={}, refLedgerId={}, restored={}, balanceAfter={}, ledgerId={}",
                userId, ledgerId, restored, account.getBalance(), ledger.getLedgerId());
        return PointsAssembler.toRefundResult(ledger);
    }

    private PointsRefundResult replay(PointsLedger ledger, String commandHash) {
        if (!commandHash.equals(ledger.getCommandHash())) {
            throw new PointsException(PointsErrorCode.POINTS_IDEMPOTENCY_CONFLICT);
        }
        if (ledger.getDirection() != LedgerDirection.CONSUME_REFUND) {
            throw new PointsException(PointsErrorCode.POINTS_IDEMPOTENCY_CONFLICT);
        }
        return PointsAssembler.toRefundResult(ledger);
    }

    private PointsType requirePointsType(String value) {
        PointsType pointsType = PointsType.parse(value);
        if (pointsType == null) {
            throw PointsException.invalidArgument("pointsType 不合法");
        }
        return pointsType;
    }
}
