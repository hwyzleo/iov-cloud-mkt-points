package net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.converter;

import com.github.pagehelper.Page;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.AccountStatus;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.EntryStatus;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.LedgerDirection;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.OutboxState;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.PointsType;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.RuleStatus;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.SceneType;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsErrorCode;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsException;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsAccount;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsConsumeAllocation;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsEntry;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsLedger;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsOperation;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsOutboxRecord;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsRule;
import net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.po.PointsAccountPo;
import net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.po.PointsConsumeAllocationPo;
import net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.po.PointsEntryPo;
import net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.po.PointsLedgerPo;
import net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.po.PointsOperationPo;
import net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.po.PointsOutboxPo;
import net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.po.PointsRulePo;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 积分域 DO ⇄ Domain 转换器（对象隔离强制转换链的一环）。
 *
 * @author hwyz_leo
 */
public final class PointsConverter {

    private PointsConverter() {
    }

    public static PointsAccountPo fromDomain(PointsAccount account) {
        PointsAccountPo po = new PointsAccountPo();
        po.setId(account.getId());
        po.setUserId(account.getUserId());
        po.setPointsType(account.getPointsType().name());
        po.setBalance(account.getBalance());
        po.setTotalEarned(account.getTotalEarned());
        po.setTotalConsumed(account.getTotalConsumed());
        po.setStatus(account.getStatus().name());
        po.setLockVersion(account.getLockVersion());
        po.setCreateBy(account.getCreateBy());
        po.setCreateTime(account.getCreateTime());
        po.setModifyBy(account.getModifyBy());
        po.setModifyTime(account.getModifyTime());
        return po;
    }

    public static PointsAccount toDomain(PointsAccountPo po) {
        AccountStatus status = AccountStatus.parse(po.getStatus());
        if (status == null) {
            throw new PointsException(PointsErrorCode.POINTS_TEMPORARILY_UNAVAILABLE, "账户状态数据非法");
        }
        return PointsAccount.builder()
                .id(po.getId())
                .userId(po.getUserId())
                .pointsType(PointsType.valueOf(po.getPointsType()))
                .balance(po.getBalance())
                .totalEarned(po.getTotalEarned())
                .totalConsumed(po.getTotalConsumed())
                .status(status)
                .lockVersion(po.getLockVersion())
                .createBy(po.getCreateBy())
                .createTime(po.getCreateTime())
                .modifyBy(po.getModifyBy())
                .modifyTime(po.getModifyTime())
                .build();
    }

    public static PointsEntryPo fromDomain(PointsEntry entry) {
        PointsEntryPo po = new PointsEntryPo();
        po.setId(entry.getId());
        po.setEntryId(entry.getEntryId());
        po.setUserId(entry.getUserId());
        po.setPointsType(entry.getPointsType().name());
        po.setSourceType(entry.getSourceType());
        po.setAmount(entry.getAmount());
        po.setRemainingAmount(entry.getRemainingAmount());
        po.setExpireAt(entry.getExpireAt());
        po.setRequestId(entry.getRequestId());
        po.setBizId(entry.getBizId());
        po.setStatus(entry.getStatus().name());
        po.setCreateBy(entry.getCreateBy());
        po.setCreateTime(entry.getCreateTime());
        po.setModifyBy(entry.getModifyBy());
        po.setModifyTime(entry.getModifyTime());
        return po;
    }

    public static PointsEntry toDomain(PointsEntryPo po) {
        EntryStatus status = EntryStatus.parse(po.getStatus());
        if (status == null) {
            throw new PointsException(PointsErrorCode.POINTS_TEMPORARILY_UNAVAILABLE, "入账明细状态数据非法");
        }
        return PointsEntry.builder()
                .id(po.getId())
                .entryId(po.getEntryId())
                .userId(po.getUserId())
                .pointsType(PointsType.valueOf(po.getPointsType()))
                .sourceType(po.getSourceType())
                .amount(po.getAmount())
                .remainingAmount(po.getRemainingAmount())
                .expireAt(po.getExpireAt())
                .requestId(po.getRequestId())
                .bizId(po.getBizId())
                .status(status)
                .createBy(po.getCreateBy())
                .createTime(po.getCreateTime())
                .modifyBy(po.getModifyBy())
                .modifyTime(po.getModifyTime())
                .build();
    }

    public static PointsLedgerPo fromDomain(PointsLedger ledger) {
        PointsLedgerPo po = new PointsLedgerPo();
        po.setId(ledger.getId());
        po.setLedgerId(ledger.getLedgerId());
        po.setUserId(ledger.getUserId());
        po.setPointsType(ledger.getPointsType().name());
        po.setDirection(ledger.getDirection().name());
        po.setAmount(ledger.getAmount());
        po.setBalanceAfter(ledger.getBalanceAfter());
        po.setSourceType(ledger.getSourceType());
        po.setConsumeType(ledger.getConsumeType());
        po.setBizId(ledger.getBizId());
        po.setRequestId(ledger.getRequestId());
        po.setRefLedgerId(ledger.getRefLedgerId());
        po.setOperator(ledger.getOperator());
        po.setOccurredAt(ledger.getOccurredAt());
        po.setRemark(ledger.getRemark());
        po.setCommandHash(ledger.getCommandHash());
        return po;
    }

    public static PointsLedger toDomain(PointsLedgerPo po) {
        LedgerDirection direction = LedgerDirection.parse(po.getDirection());
        if (direction == null) {
            throw new PointsException(PointsErrorCode.POINTS_TEMPORARILY_UNAVAILABLE, "流水方向数据非法");
        }
        return PointsLedger.builder()
                .id(po.getId())
                .ledgerId(po.getLedgerId())
                .userId(po.getUserId())
                .pointsType(PointsType.valueOf(po.getPointsType()))
                .direction(direction)
                .amount(po.getAmount())
                .balanceAfter(po.getBalanceAfter())
                .sourceType(po.getSourceType())
                .consumeType(po.getConsumeType())
                .bizId(po.getBizId())
                .requestId(po.getRequestId())
                .refLedgerId(po.getRefLedgerId())
                .operator(po.getOperator())
                .occurredAt(po.getOccurredAt())
                .remark(po.getRemark())
                .commandHash(po.getCommandHash())
                .build();
    }

    public static PointsConsumeAllocationPo fromDomain(PointsConsumeAllocation allocation) {
        PointsConsumeAllocationPo po = new PointsConsumeAllocationPo();
        po.setId(allocation.getId());
        po.setLedgerId(allocation.getLedgerId());
        po.setEntryId(allocation.getEntryId());
        po.setAmount(allocation.getAmount());
        po.setCreateTime(allocation.getCreateTime());
        return po;
    }

    public static PointsConsumeAllocation toDomain(PointsConsumeAllocationPo po) {
        return PointsConsumeAllocation.builder()
                .id(po.getId())
                .ledgerId(po.getLedgerId())
                .entryId(po.getEntryId())
                .amount(po.getAmount())
                .createTime(po.getCreateTime())
                .build();
    }

    public static PointsRulePo fromDomain(PointsRule rule) {
        PointsRulePo po = new PointsRulePo();
        po.setId(rule.getId());
        po.setRuleCode(rule.getRuleCode());
        po.setRuleName(rule.getRuleName());
        po.setSceneType(rule.getSceneType().name());
        po.setSceneValue(rule.getSceneValue());
        po.setPointsValue(rule.getPointsValue());
        po.setSingleLimit(rule.getSingleLimit());
        po.setDailyLimit(rule.getDailyLimit());
        po.setWeeklyLimit(rule.getWeeklyLimit());
        po.setMonthlyLimit(rule.getMonthlyLimit());
        po.setValidDays(rule.getValidDays());
        po.setValidFrom(rule.getValidFrom());
        po.setValidTo(rule.getValidTo());
        po.setStatus(rule.getStatus().name());
        po.setLockVersion(rule.getLockVersion());
        po.setCreateBy(rule.getCreateBy());
        po.setCreateTime(rule.getCreateTime());
        po.setModifyBy(rule.getModifyBy());
        po.setModifyTime(rule.getModifyTime());
        return po;
    }

    public static PointsRule toDomain(PointsRulePo po) {
        SceneType sceneType = SceneType.parse(po.getSceneType());
        RuleStatus status = RuleStatus.parse(po.getStatus());
        if (sceneType == null || status == null) {
            throw new PointsException(PointsErrorCode.POINTS_TEMPORARILY_UNAVAILABLE, "规则数据非法");
        }
        return PointsRule.builder()
                .id(po.getId())
                .ruleCode(po.getRuleCode())
                .ruleName(po.getRuleName())
                .sceneType(sceneType)
                .sceneValue(po.getSceneValue())
                .pointsValue(po.getPointsValue())
                .singleLimit(po.getSingleLimit())
                .dailyLimit(po.getDailyLimit())
                .weeklyLimit(po.getWeeklyLimit())
                .monthlyLimit(po.getMonthlyLimit())
                .validDays(po.getValidDays())
                .validFrom(po.getValidFrom())
                .validTo(po.getValidTo())
                .status(status)
                .lockVersion(po.getLockVersion())
                .createBy(po.getCreateBy())
                .createTime(po.getCreateTime())
                .modifyBy(po.getModifyBy())
                .modifyTime(po.getModifyTime())
                .build();
    }

    public static PointsOperationPo fromDomain(PointsOperation operation) {
        PointsOperationPo po = new PointsOperationPo();
        po.setId(operation.getId());
        po.setOperationId(operation.getOperationId());
        po.setAction(operation.getAction());
        po.setObjectType(operation.getObjectType());
        po.setObjectId(operation.getObjectId());
        po.setOperator(operation.getOperator());
        po.setOperatedAt(operation.getOperatedAt());
        po.setResult(operation.getResult());
        po.setRequestId(operation.getRequestId());
        po.setTraceId(operation.getTraceId());
        po.setRemark(operation.getRemark());
        return po;
    }

    public static PointsOperation toDomain(PointsOperationPo po) {
        return PointsOperation.builder()
                .id(po.getId())
                .operationId(po.getOperationId())
                .action(po.getAction())
                .objectType(po.getObjectType())
                .objectId(po.getObjectId())
                .operator(po.getOperator())
                .operatedAt(po.getOperatedAt())
                .result(po.getResult())
                .requestId(po.getRequestId())
                .traceId(po.getTraceId())
                .remark(po.getRemark())
                .build();
    }

    public static PointsOutboxPo fromDomain(PointsOutboxRecord record) {
        PointsOutboxPo po = new PointsOutboxPo();
        po.setId(record.getId());
        po.setEventId(record.getEventId());
        po.setEventType(record.getEventType());
        po.setAggregateType(record.getAggregateType());
        po.setAggregateId(record.getAggregateId());
        po.setTopic(record.getTopic());
        po.setMessageKey(record.getMessageKey());
        po.setPayload(record.getPayload());
        po.setPublishState(record.getPublishState().name());
        po.setRetryCount(record.getRetryCount());
        po.setNextRetryTime(record.getNextRetryTime());
        po.setPublishedAt(record.getPublishedAt());
        po.setLastError(record.getLastError());
        po.setCreateTime(record.getCreateTime());
        po.setModifyTime(record.getModifyTime());
        return po;
    }

    public static PointsOutboxRecord toDomain(PointsOutboxPo po) {
        OutboxState state = OutboxState.parse(po.getPublishState());
        if (state == null) {
            throw new PointsException(PointsErrorCode.POINTS_TEMPORARILY_UNAVAILABLE, "发件箱状态数据非法");
        }
        return PointsOutboxRecord.builder()
                .id(po.getId())
                .eventId(po.getEventId())
                .eventType(po.getEventType())
                .aggregateType(po.getAggregateType())
                .aggregateId(po.getAggregateId())
                .topic(po.getTopic())
                .messageKey(po.getMessageKey())
                .payload(po.getPayload())
                .publishState(state)
                .retryCount(po.getRetryCount() == null ? 0 : po.getRetryCount())
                .nextRetryTime(po.getNextRetryTime())
                .publishedAt(po.getPublishedAt())
                .lastError(po.getLastError())
                .createTime(po.getCreateTime())
                .modifyTime(po.getModifyTime())
                .build();
    }

    /**
     * 保留 PageHelper 分页元数据（禁止在内存中分页）。
     *
     * @param source 原列表
     * @param target 转换后列表
     * @param <S>    原类型
     * @param <T>    目标类型
     * @return 保留分页信息的目标列表
     */
    @SuppressWarnings("unchecked")
    public static <S, T> List<T> preservePage(List<S> source, List<T> target) {
        if (source instanceof Page<S> page) {
            Page<T> paged = new Page<>(page.getPageNum(), page.getPageSize(), page.isCount());
            paged.setTotal(page.getTotal());
            paged.addAll(target);
            return paged;
        }
        return target;
    }

    /**
     * 域对象列表转换。
     *
     * @param list   源列表
     * @param mapper 转换函数
     * @param <S>    源类型
     * @param <T>    目标类型
     * @return 目标列表
     */
    public static <S, T> List<T> map(List<S> list, java.util.function.Function<S, T> mapper) {
        return list.stream().map(mapper).collect(Collectors.toList());
    }
}
