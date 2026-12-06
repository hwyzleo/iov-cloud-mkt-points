package net.hwyz.iov.cloud.mkt.points.service.application.assembler;

import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsAccountResult;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsAdjustResult;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsConsumeResult;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsEarnResult;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsLedgerResult;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsOperationResult;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsRefundResult;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsRuleResult;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsAccount;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsEntry;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsLedger;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsOperation;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsRule;

/**
 * 领域对象 → 应用出参转换器。
 *
 * @author hwyz_leo
 */
public final class PointsAssembler {

    private PointsAssembler() {
    }

    public static PointsAccountResult toAccountResult(PointsAccount account) {
        return PointsAccountResult.builder()
                .userId(account.getUserId())
                .pointsType(account.getPointsType().name())
                .balance(account.getBalance())
                .totalEarned(account.getTotalEarned())
                .totalConsumed(account.getTotalConsumed())
                .status(account.getStatus().name())
                .lockVersion(account.getLockVersion())
                .updatedAt(account.getModifyTime())
                .build();
    }

    public static PointsEarnResult toEarnResult(PointsLedger ledger, PointsEntry entry) {
        return PointsEarnResult.builder()
                .ledgerId(ledger.getLedgerId())
                .entryId(entry == null ? null : entry.getEntryId())
                .userId(ledger.getUserId())
                .pointsType(ledger.getPointsType().name())
                .amount(ledger.getAmount())
                .balanceAfter(ledger.getBalanceAfter())
                .expireAt(entry == null ? null : entry.getExpireAt())
                .occurredAt(ledger.getOccurredAt())
                .build();
    }

    public static PointsConsumeResult toConsumeResult(PointsLedger ledger) {
        return PointsConsumeResult.builder()
                .ledgerId(ledger.getLedgerId())
                .userId(ledger.getUserId())
                .pointsType(ledger.getPointsType().name())
                .amount(ledger.getAmount())
                .balanceAfter(ledger.getBalanceAfter())
                .occurredAt(ledger.getOccurredAt())
                .build();
    }

    public static PointsRefundResult toRefundResult(PointsLedger ledger) {
        return PointsRefundResult.builder()
                .ledgerId(ledger.getLedgerId())
                .refLedgerId(ledger.getRefLedgerId())
                .userId(ledger.getUserId())
                .pointsType(ledger.getPointsType().name())
                .amount(ledger.getAmount())
                .balanceAfter(ledger.getBalanceAfter())
                .occurredAt(ledger.getOccurredAt())
                .build();
    }

    public static PointsAdjustResult toAdjustResult(PointsLedger ledger, PointsEntry entry) {
        return PointsAdjustResult.builder()
                .ledgerId(ledger.getLedgerId())
                .entryId(entry == null ? null : entry.getEntryId())
                .userId(ledger.getUserId())
                .pointsType(ledger.getPointsType().name())
                .direction(ledger.getDirection().name())
                .amount(ledger.getAmount())
                .balanceAfter(ledger.getBalanceAfter())
                .expireAt(entry == null ? null : entry.getExpireAt())
                .occurredAt(ledger.getOccurredAt())
                .build();
    }

    public static PointsLedgerResult toLedgerResult(PointsLedger ledger) {
        return PointsLedgerResult.builder()
                .ledgerId(ledger.getLedgerId())
                .userId(ledger.getUserId())
                .pointsType(ledger.getPointsType().name())
                .direction(ledger.getDirection().name())
                .amount(ledger.getAmount())
                .balanceAfter(ledger.getBalanceAfter())
                .sourceType(ledger.getSourceType())
                .consumeType(ledger.getConsumeType())
                .bizId(ledger.getBizId())
                .requestId(ledger.getRequestId())
                .refLedgerId(ledger.getRefLedgerId())
                .operator(ledger.getOperator())
                .occurredAt(ledger.getOccurredAt())
                .remark(ledger.getRemark())
                .build();
    }

    public static PointsRuleResult toRuleResult(PointsRule rule) {
        return PointsRuleResult.builder()
                .ruleCode(rule.getRuleCode())
                .ruleName(rule.getRuleName())
                .sceneType(rule.getSceneType().name())
                .sceneValue(rule.getSceneValue())
                .pointsValue(rule.getPointsValue())
                .singleLimit(rule.getSingleLimit())
                .dailyLimit(rule.getDailyLimit())
                .weeklyLimit(rule.getWeeklyLimit())
                .monthlyLimit(rule.getMonthlyLimit())
                .validDays(rule.getValidDays())
                .validFrom(rule.getValidFrom())
                .validTo(rule.getValidTo())
                .status(rule.getStatus().name())
                .lockVersion(rule.getLockVersion())
                .updatedAt(rule.getModifyTime())
                .build();
    }

    public static PointsOperationResult toOperationResult(PointsOperation operation) {
        return PointsOperationResult.builder()
                .operationId(operation.getOperationId())
                .action(operation.getAction())
                .objectType(operation.getObjectType())
                .objectId(operation.getObjectId())
                .operator(operation.getOperator())
                .operatedAt(operation.getOperatedAt())
                .result(operation.getResult())
                .requestId(operation.getRequestId())
                .traceId(operation.getTraceId())
                .remark(operation.getRemark())
                .build();
    }
}
