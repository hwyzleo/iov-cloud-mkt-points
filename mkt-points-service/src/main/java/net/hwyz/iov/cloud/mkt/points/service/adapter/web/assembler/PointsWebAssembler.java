package net.hwyz.iov.cloud.mkt.points.service.adapter.web.assembler;

import net.hwyz.iov.cloud.mkt.points.api.vo.response.PointsBalanceResponse;
import net.hwyz.iov.cloud.mkt.points.api.vo.response.PointsLedgerResponse;
import net.hwyz.iov.cloud.mkt.points.service.adapter.web.vo.request.PointsRuleSaveRequest;
import net.hwyz.iov.cloud.mkt.points.service.adapter.web.vo.response.PointsAccountResponse;
import net.hwyz.iov.cloud.mkt.points.service.adapter.web.vo.response.PointsAdjustResponse;
import net.hwyz.iov.cloud.mkt.points.service.adapter.web.vo.response.PointsExpireResponse;
import net.hwyz.iov.cloud.mkt.points.service.adapter.web.vo.response.PointsOperationResponse;
import net.hwyz.iov.cloud.mkt.points.service.adapter.web.vo.response.PointsRuleResponse;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.cmd.PointsRuleCmd;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsAccountResult;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsAdjustResult;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsExpireResult;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsLedgerResult;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsOperationResult;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsRuleResult;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Web VO ⇄ 应用 DTO 转换器。
 *
 * @author hwyz_leo
 */
public final class PointsWebAssembler {

    private PointsWebAssembler() {
    }

    public static PointsRuleCmd toCreateCmd(PointsRuleSaveRequest request, String operator) {
        return PointsRuleCmd.builder()
                .ruleCode(request.getRuleCode())
                .ruleName(request.getRuleName())
                .sceneType(request.getSceneType())
                .sceneValue(request.getSceneValue())
                .pointsValue(request.getPointsValue())
                .singleLimit(request.getSingleLimit())
                .dailyLimit(request.getDailyLimit())
                .weeklyLimit(request.getWeeklyLimit())
                .monthlyLimit(request.getMonthlyLimit())
                .validDays(request.getValidDays())
                .validFrom(request.getValidFrom())
                .validTo(request.getValidTo())
                .status(request.getStatus())
                .expectedLockVersion(request.getExpectedLockVersion())
                .operator(operator)
                .build();
    }

    public static PointsRuleCmd toUpdateCmd(String ruleCode, PointsRuleSaveRequest request, String operator) {
        PointsRuleCmd cmd = toCreateCmd(request, operator);
        cmd.setRuleCode(ruleCode);
        return cmd;
    }

    public static PointsAccountResponse toAccountResponse(PointsAccountResult result) {
        return PointsAccountResponse.builder()
                .userId(result.getUserId())
                .pointsType(result.getPointsType())
                .balance(result.getBalance())
                .totalEarned(result.getTotalEarned())
                .totalConsumed(result.getTotalConsumed())
                .status(result.getStatus())
                .lockVersion(result.getLockVersion())
                .updatedAt(result.getUpdatedAt())
                .build();
    }

    public static net.hwyz.iov.cloud.mkt.points.service.adapter.web.vo.response.PointsLedgerResponse
            toLedgerResponse(PointsLedgerResult result) {
        return net.hwyz.iov.cloud.mkt.points.service.adapter.web.vo.response.PointsLedgerResponse.builder()
                .ledgerId(result.getLedgerId())
                .userId(result.getUserId())
                .pointsType(result.getPointsType())
                .direction(result.getDirection())
                .amount(result.getAmount())
                .balanceAfter(result.getBalanceAfter())
                .sourceType(result.getSourceType())
                .consumeType(result.getConsumeType())
                .bizId(result.getBizId())
                .requestId(result.getRequestId())
                .refLedgerId(result.getRefLedgerId())
                .operator(result.getOperator())
                .occurredAt(result.getOccurredAt())
                .remark(result.getRemark())
                .build();
    }

    public static PointsRuleResponse toRuleResponse(PointsRuleResult result) {
        return PointsRuleResponse.builder()
                .ruleCode(result.getRuleCode())
                .ruleName(result.getRuleName())
                .sceneType(result.getSceneType())
                .sceneValue(result.getSceneValue())
                .pointsValue(result.getPointsValue())
                .singleLimit(result.getSingleLimit())
                .dailyLimit(result.getDailyLimit())
                .weeklyLimit(result.getWeeklyLimit())
                .monthlyLimit(result.getMonthlyLimit())
                .validDays(result.getValidDays())
                .validFrom(result.getValidFrom())
                .validTo(result.getValidTo())
                .status(result.getStatus())
                .lockVersion(result.getLockVersion())
                .updatedAt(result.getUpdatedAt())
                .build();
    }

    public static PointsAdjustResponse toAdjustResponse(PointsAdjustResult result) {
        return PointsAdjustResponse.builder()
                .ledgerId(result.getLedgerId())
                .entryId(result.getEntryId())
                .userId(result.getUserId())
                .pointsType(result.getPointsType())
                .direction(result.getDirection())
                .amount(result.getAmount())
                .balanceAfter(result.getBalanceAfter())
                .expireAt(result.getExpireAt())
                .occurredAt(result.getOccurredAt())
                .build();
    }

    public static PointsOperationResponse toOperationResponse(PointsOperationResult result) {
        return PointsOperationResponse.builder()
                .operationId(result.getOperationId())
                .action(result.getAction())
                .objectType(result.getObjectType())
                .objectId(result.getObjectId())
                .operator(result.getOperator())
                .operatedAt(result.getOperatedAt())
                .result(result.getResult())
                .requestId(result.getRequestId())
                .traceId(result.getTraceId())
                .remark(result.getRemark())
                .build();
    }

    public static PointsExpireResponse toExpireResponse(PointsExpireResult result) {
        return PointsExpireResponse.builder()
                .scannedEntries(result.getScannedEntries())
                .expiredEntries(result.getExpiredEntries())
                .expiredAmount(result.getExpiredAmount())
                .executedAt(result.getExecutedAt())
                .build();
    }

    public static PointsBalanceResponse toBalanceApiResponse(PointsAccountResult result) {
        return PointsBalanceResponse.builder()
                .userId(result.getUserId())
                .pointsType(result.getPointsType())
                .balance(result.getBalance())
                .totalEarned(result.getTotalEarned())
                .totalConsumed(result.getTotalConsumed())
                .status(result.getStatus())
                .updatedAt(result.getUpdatedAt())
                .build();
    }

    public static PointsLedgerResponse toApiLedgerResponse(PointsLedgerResult result) {
        return PointsLedgerResponse.builder()
                .ledgerId(result.getLedgerId())
                .userId(result.getUserId())
                .pointsType(result.getPointsType())
                .direction(result.getDirection())
                .amount(result.getAmount())
                .balanceAfter(result.getBalanceAfter())
                .sourceType(result.getSourceType())
                .consumeType(result.getConsumeType())
                .bizId(result.getBizId())
                .requestId(result.getRequestId())
                .refLedgerId(result.getRefLedgerId())
                .operator(result.getOperator())
                .occurredAt(result.getOccurredAt())
                .remark(result.getRemark())
                .build();
    }

    public static List<PointsLedgerResponse> toApiLedgerResponses(List<PointsLedgerResult> results) {
        return results.stream().map(PointsWebAssembler::toApiLedgerResponse).collect(Collectors.toList());
    }

    public static List<PointsAccountResponse> toAccountResponses(List<PointsAccountResult> results) {
        return results.stream().map(PointsWebAssembler::toAccountResponse).collect(Collectors.toList());
    }

    public static List<net.hwyz.iov.cloud.mkt.points.service.adapter.web.vo.response.PointsLedgerResponse>
            toLedgerResponses(List<PointsLedgerResult> results) {
        return results.stream().map(PointsWebAssembler::toLedgerResponse).collect(Collectors.toList());
    }

    public static List<PointsRuleResponse> toRuleResponses(List<PointsRuleResult> results) {
        return results.stream().map(PointsWebAssembler::toRuleResponse).collect(Collectors.toList());
    }

    public static List<PointsOperationResponse> toOperationResponses(List<PointsOperationResult> results) {
        return results.stream().map(PointsWebAssembler::toOperationResponse).collect(Collectors.toList());
    }
}
