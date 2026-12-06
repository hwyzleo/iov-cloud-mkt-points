package net.hwyz.iov.cloud.mkt.points.service.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.cmd.PointsExpireRunCmd;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsExpireResult;
import net.hwyz.iov.cloud.mkt.points.service.common.constant.PointsSystemConstants;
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
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsEntry;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsLedger;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsOperation;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsAccountRepository;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsEntryRepository;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsLedgerRepository;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsOperationRepository;
import net.hwyz.iov.cloud.mkt.points.service.infrastructure.config.PointsProperties;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * 到期清算应用服务（D-005）。
 * <p>
 * 扫描 {@code expire_at <= now AND remaining_amount > 0} 的明细，按账户分组、按账户标识排序后
 * 逐笔清零：扣减余额 + 写 EXPIRE 流水 + Outbox 同事务完成；以 {@code EXPIRE:{entryId}} 作为幂等键，
 * 重复执行不会重复扣减（AC-025 / AC-026）。
 *
 * @author hwyz_leo
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PointsExpireAppService {

    private final PointsAccountRepository pointsAccountRepository;
    private final PointsEntryRepository pointsEntryRepository;
    private final PointsLedgerRepository pointsLedgerRepository;
    private final PointsOperationRepository pointsOperationRepository;
    private final PointsEventAppender pointsEventAppender;
    private final PointsProperties pointsProperties;
    private final Clock clock;

    /**
     * 执行一批到期清算（调度与手动触发共用）。
     *
     * @param batchSize 单批上限
     * @param operator  操作者
     * @return 清算结果
     */
    @Transactional(rollbackFor = Exception.class)
    public PointsExpireResult expireBatch(int batchSize, String operator) {
        int limit = batchSize <= 0 ? pointsProperties.getExpire().getBatchSize() : batchSize;
        Instant now = clock.instant();
        List<PointsEntry> expiredEntries = pointsEntryRepository.lockExpired(now, limit);
        if (expiredEntries.isEmpty()) {
            return PointsExpireResult.builder()
                    .scannedEntries(0)
                    .expiredEntries(0)
                    .expiredAmount(0)
                    .executedAt(now)
                    .build();
        }

        Map<String, List<PointsEntry>> grouped = new TreeMap<>();
        for (PointsEntry entry : expiredEntries) {
            String key = entry.getUserId() + "|" + entry.getPointsType().name();
            grouped.computeIfAbsent(key, ignored -> new ArrayList<>()).add(entry);
        }

        int expiredCount = 0;
        long expiredTotal = 0;
        for (Map.Entry<String, List<PointsEntry>> group : grouped.entrySet()) {
            PointsEntry first = group.getValue().get(0);
            PointsType pointsType = first.getPointsType();
            PointsAccount account = pointsAccountRepository.lockOrOpen(first.getUserId(), pointsType,
                    operator, now);
            int expectedVersion = account.getLockVersion();
            boolean accountChanged = false;
            for (PointsEntry entry : group.getValue()) {
                String requestId = PointsIdGenerator.expireRequestId(entry.getEntryId());
                if (pointsLedgerRepository.findByRequestId(pointsType, requestId).isPresent()) {
                    continue;
                }
                long expiredAmount = entry.expire(operator, now);
                if (expiredAmount <= 0) {
                    continue;
                }
                if (pointsEntryRepository.update(entry) == 0) {
                    throw new PointsException(PointsErrorCode.POINTS_TEMPORARILY_UNAVAILABLE,
                            "入账明细清零失败");
                }
                account.decreaseForExpire(expiredAmount, operator, now);
                accountChanged = true;
                PointsLedger ledger = PointsLedger.builder()
                        .ledgerId(PointsIdGenerator.ledgerId())
                        .userId(entry.getUserId())
                        .pointsType(pointsType)
                        .direction(LedgerDirection.EXPIRE)
                        .amount(expiredAmount)
                        .balanceAfter(account.getBalance())
                        .sourceType(entry.getSourceType())
                        .bizId(entry.getBizId())
                        .requestId(requestId)
                        .operator(operator)
                        .occurredAt(now)
                        .commandHash(PointsCommandHash.of("EXPIRE", entry.getEntryId()))
                        .build();
                pointsLedgerRepository.insert(ledger);
                pointsEventAppender.append(LedgerDirection.EXPIRE.name(), entry.getUserId(), pointsType,
                        expiredAmount, account.getBalance(), entry.getSourceType(), null, entry.getBizId(),
                        requestId, ledger.getLedgerId());
                expiredCount++;
                expiredTotal += expiredAmount;
            }
            if (accountChanged && pointsAccountRepository.update(account, expectedVersion) == 0) {
                throw new PointsException(PointsErrorCode.POINTS_VERSION_CONFLICT);
            }
            if (accountChanged) {
                account.markUpdated();
            }
        }
        log.info("到期清算完成: scanned={}, expiredEntries={}, expiredAmount={}, operator={}",
                expiredEntries.size(), expiredCount, expiredTotal, operator);
        return PointsExpireResult.builder()
                .scannedEntries(expiredEntries.size())
                .expiredEntries(expiredCount)
                .expiredAmount(expiredTotal)
                .executedAt(now)
                .build();
    }

    /**
     * 管理端手动触发一批清算并留痕（EXPIRE_RUN）。
     *
     * @param cmd 触发命令
     * @return 清算结果
     */
    @Transactional(rollbackFor = Exception.class)
    public PointsExpireResult trigger(PointsExpireRunCmd cmd) {
        String operator = PointsGuard.requireText(cmd.getOperator(), "operator");
        int batchSize = cmd.getBatchSize() == null
                ? pointsProperties.getExpire().getBatchSize() : cmd.getBatchSize();
        if (batchSize <= 0) {
            throw PointsException.invalidArgument("batchSize 必须大于 0");
        }
        PointsExpireResult result = expireBatch(batchSize, operator);
        pointsOperationRepository.insert(PointsOperation.builder()
                .operationId(PointsIdGenerator.operationId())
                .action(PointsOperationActions.EXPIRE_RUN)
                .objectType(PointsOperationActions.OBJECT_ACCOUNT)
                .objectId("BATCH")
                .operator(operator)
                .operatedAt(result.getExecutedAt())
                .result(PointsOperationActions.RESULT_SUCCESS)
                .traceId(TraceContext.currentTraceId())
                .remark("scanned=" + result.getScannedEntries() + ";expiredEntries="
                        + result.getExpiredEntries() + ";expiredAmount=" + result.getExpiredAmount())
                .build());
        return result;
    }

    /**
     * 调度入口（系统操作者）。
     *
     * @return 清算结果
     */
    public PointsExpireResult scheduledExpire() {
        return expireBatch(pointsProperties.getExpire().getBatchSize(),
                PointsSystemConstants.SYSTEM_OPERATOR);
    }
}
