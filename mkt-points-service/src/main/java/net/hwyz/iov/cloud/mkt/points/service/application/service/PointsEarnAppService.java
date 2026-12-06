package net.hwyz.iov.cloud.mkt.points.service.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.points.service.application.assembler.PointsAssembler;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.cmd.PointsEarnCmd;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsEarnResult;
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
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsEntry;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsLedger;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsRule;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsAccountRepository;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsEntryRepository;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsLedgerRepository;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsRuleRepository;
import net.hwyz.iov.cloud.mkt.points.service.domain.service.PointsExpiryPolicy;
import net.hwyz.iov.cloud.mkt.points.service.domain.service.PointsPeriods;
import net.hwyz.iov.cloud.mkt.points.service.domain.service.PointsRuleMatcher;
import net.hwyz.iov.cloud.mkt.points.service.infrastructure.config.PointsProperties;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;

/**
 * 积分获取应用服务（D-002）。
 * <p>
 * 同一事务内完成：规则与上限校验、惰性开户、幂等、记入账明细、更新账户、写 EARN 流水与 Outbox；
 * 失败整体回滚，不出现「余额已加但流水缺失」。
 *
 * @author hwyz_leo
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PointsEarnAppService {

    private final PointsAccountRepository pointsAccountRepository;
    private final PointsEntryRepository pointsEntryRepository;
    private final PointsLedgerRepository pointsLedgerRepository;
    private final PointsRuleRepository pointsRuleRepository;
    private final PointsEventAppender pointsEventAppender;
    private final PointsProperties pointsProperties;
    private final Clock clock;

    /**
     * 积分获取。
     *
     * @param cmd 获取命令
     * @return 获取结果
     */
    @Transactional(rollbackFor = Exception.class)
    public PointsEarnResult earn(PointsEarnCmd cmd) {
        String userId = PointsGuard.requireText(cmd.getUserId(), "userId");
        PointsType pointsType = requirePointsType(cmd.getPointsType());
        String sourceType = PointsGuard.requireText(cmd.getSourceType(), "sourceType");
        long amount = PointsGuard.requirePositive(cmd.getAmount(), "amount");
        String requestId = PointsGuard.requireText(cmd.getRequestId(), "requestId");
        String bizId = PointsGuard.optionalText(cmd.getBizId(), "bizId");
        String commandHash = PointsCommandHash.of("EARN", userId, pointsType.name(), sourceType,
                String.valueOf(amount), bizId);

        Optional<PointsLedger> existing = pointsLedgerRepository.findByRequestId(pointsType, requestId);
        if (existing.isPresent()) {
            return replay(existing.get(), commandHash);
        }

        Instant now = clock.instant();
        PointsRule rule = PointsRuleMatcher.match(pointsRuleRepository.findByScene(SceneType.EARN, sourceType),
                SceneType.EARN, sourceType, now);
        rule.validateSingleLimit(amount);
        PointsPeriods.Windows windows = PointsPeriods.of(now);
        long daily = pointsLedgerRepository.sumPeriodAmount(pointsType, userId, LedgerDirection.EARN,
                sourceType, windows.dayStart(), windows.endExclusive());
        long weekly = pointsLedgerRepository.sumPeriodAmount(pointsType, userId, LedgerDirection.EARN,
                sourceType, windows.weekStart(), windows.endExclusive());
        long monthly = pointsLedgerRepository.sumPeriodAmount(pointsType, userId, LedgerDirection.EARN,
                sourceType, windows.monthStart(), windows.endExclusive());
        rule.validatePeriodLimits(daily, weekly, monthly, amount);

        PointsAccount account = pointsAccountRepository.lockOrOpen(userId, pointsType,
                PointsSystemConstants.SYSTEM_OPERATOR, now);
        int expectedVersion = account.getLockVersion();
        account.grant(amount, PointsSystemConstants.SYSTEM_OPERATOR, now);
        if (pointsAccountRepository.update(account, expectedVersion) == 0) {
            throw new PointsException(PointsErrorCode.POINTS_VERSION_CONFLICT);
        }
        account.markUpdated();

        Instant expireAt = PointsExpiryPolicy.computeExpireAt(rule, now,
                pointsProperties.getDefaultValidDays());
        PointsEntry entry = PointsEntry.earn(PointsIdGenerator.entryId(), userId, pointsType, sourceType,
                amount, expireAt, requestId, bizId, PointsSystemConstants.SYSTEM_OPERATOR, now);
        pointsEntryRepository.insert(entry);

        PointsLedger ledger = PointsLedger.builder()
                .ledgerId(PointsIdGenerator.ledgerId())
                .userId(userId)
                .pointsType(pointsType)
                .direction(LedgerDirection.EARN)
                .amount(amount)
                .balanceAfter(account.getBalance())
                .sourceType(sourceType)
                .bizId(bizId)
                .requestId(requestId)
                .operator(PointsSystemConstants.SYSTEM_OPERATOR)
                .occurredAt(now)
                .commandHash(commandHash)
                .build();
        pointsLedgerRepository.insert(ledger);
        pointsEventAppender.append(LedgerDirection.EARN.name(), userId, pointsType, amount,
                account.getBalance(), sourceType, null, bizId, requestId, ledger.getLedgerId());
        log.info("积分获取成功: userId={}, pointsType={}, sourceType={}, amount={}, balanceAfter={}, ledgerId={}",
                userId, pointsType, sourceType, amount, account.getBalance(), ledger.getLedgerId());
        return PointsAssembler.toEarnResult(ledger, entry);
    }

    private PointsEarnResult replay(PointsLedger ledger, String commandHash) {
        if (!commandHash.equals(ledger.getCommandHash())) {
            throw new PointsException(PointsErrorCode.POINTS_IDEMPOTENCY_CONFLICT);
        }
        PointsEntry entry = pointsEntryRepository
                .findByRequestId(ledger.getPointsType(), ledger.getRequestId())
                .orElseThrow(() -> new PointsException(PointsErrorCode.POINTS_TEMPORARILY_UNAVAILABLE,
                        "幂等流水存在但入账明细缺失"));
        return PointsAssembler.toEarnResult(ledger, entry);
    }

    private PointsType requirePointsType(String value) {
        PointsType pointsType = PointsType.parse(value);
        if (pointsType == null) {
            throw PointsException.invalidArgument("pointsType 不合法");
        }
        return pointsType;
    }
}
