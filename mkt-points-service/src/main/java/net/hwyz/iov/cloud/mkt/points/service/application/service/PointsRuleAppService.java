package net.hwyz.iov.cloud.mkt.points.service.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.points.service.application.assembler.PointsAssembler;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.cmd.PointsRuleCmd;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsRuleResult;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.PointsOperationActions;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.RuleStatus;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.SceneType;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsErrorCode;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsException;
import net.hwyz.iov.cloud.mkt.points.service.common.util.PointsGuard;
import net.hwyz.iov.cloud.mkt.points.service.common.util.PointsPageMapper;
import net.hwyz.iov.cloud.mkt.points.service.common.util.PointsIdGenerator;
import net.hwyz.iov.cloud.mkt.points.service.common.util.TraceContext;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsOperation;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsRule;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsRuleSearchCriteria;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsOperationRepository;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsRuleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * 积分规则应用服务（D-004）。
 * <p>
 * 规则编码与场景不可变；同一场景只允许一条启用规则；所有维护动作留痕，
 * 变更后由获取/消耗在事务内重新匹配（不使用进程内缓存）。
 *
 * @author hwyz_leo
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PointsRuleAppService {

    private final PointsRuleRepository pointsRuleRepository;
    private final PointsOperationRepository pointsOperationRepository;
    private final Clock clock;

    /**
     * 条件检索规则（物理分页）。
     *
     * @param criteria 检索条件
     * @return 规则列表
     */
    public List<PointsRuleResult> search(PointsRuleSearchCriteria criteria) {
        return PointsPageMapper.map(pointsRuleRepository.search(criteria), PointsAssembler::toRuleResult);
    }

    /**
     * 新建规则。
     *
     * @param cmd 规则命令
     * @return 规则结果
     */
    @Transactional(rollbackFor = Exception.class)
    public PointsRuleResult create(PointsRuleCmd cmd) {
        String operator = PointsGuard.requireText(cmd.getOperator(), "operator");
        String ruleCode = PointsGuard.requireText(cmd.getRuleCode(), "ruleCode");
        String ruleName = PointsGuard.requireText(cmd.getRuleName(), "ruleName");
        SceneType sceneType = parseSceneType(cmd.getSceneType());
        String sceneValue = PointsGuard.requireText(cmd.getSceneValue(), "sceneValue");
        long pointsValue = PointsGuard.requirePositive(cmd.getPointsValue(), "pointsValue");
        RuleStatus status = cmd.getStatus() == null ? RuleStatus.DISABLED : parseStatus(cmd.getStatus());
        PointsRule.validateLimits(cmd.getSingleLimit(), cmd.getDailyLimit(), cmd.getWeeklyLimit(),
                cmd.getMonthlyLimit());
        PointsRule.validateValidDays(cmd.getValidDays());
        PointsRule.validateValidWindow(cmd.getValidFrom(), cmd.getValidTo());

        if (pointsRuleRepository.findByRuleCode(ruleCode).isPresent()) {
            throw new PointsException(PointsErrorCode.POINTS_RULE_CONFLICT, "规则编码已存在: " + ruleCode);
        }
        Instant now = clock.instant();
        if (status == RuleStatus.ENABLED) {
            ensureNoOtherActive(sceneType, sceneValue, ruleCode, now);
        }
        PointsRule rule = PointsRule.builder()
                .ruleCode(ruleCode)
                .ruleName(ruleName)
                .sceneType(sceneType)
                .sceneValue(sceneValue)
                .pointsValue(pointsValue)
                .singleLimit(cmd.getSingleLimit())
                .dailyLimit(cmd.getDailyLimit())
                .weeklyLimit(cmd.getWeeklyLimit())
                .monthlyLimit(cmd.getMonthlyLimit())
                .validDays(cmd.getValidDays())
                .validFrom(cmd.getValidFrom())
                .validTo(cmd.getValidTo())
                .status(status)
                .lockVersion(0)
                .createBy(operator)
                .createTime(now)
                .modifyBy(operator)
                .modifyTime(now)
                .build();
        pointsRuleRepository.insert(rule);
        audit(PointsOperationActions.RULE_CREATE, ruleCode, operator, now, null, ruleName);
        log.info("积分规则创建成功: ruleCode={}, scene={}/{}, status={}", ruleCode, sceneType, sceneValue, status);
        return PointsAssembler.toRuleResult(rule);
    }

    /**
     * 更新规则（乐观锁）。
     *
     * @param cmd 规则命令
     * @return 规则结果
     */
    @Transactional(rollbackFor = Exception.class)
    public PointsRuleResult update(PointsRuleCmd cmd) {
        String operator = PointsGuard.requireText(cmd.getOperator(), "operator");
        String ruleCode = PointsGuard.requireText(cmd.getRuleCode(), "ruleCode");
        PointsRule rule = pointsRuleRepository.findByRuleCode(ruleCode)
                .orElseThrow(() -> new PointsException(PointsErrorCode.POINTS_RULE_NOT_FOUND));
        RuleStatus targetStatus = cmd.getStatus() == null ? rule.getStatus() : parseStatus(cmd.getStatus());
        Instant now = clock.instant();
        if (targetStatus == RuleStatus.ENABLED) {
            ensureNoOtherActive(rule.getSceneType(), rule.getSceneValue(), ruleCode, now);
        }
        long pointsValue = cmd.getPointsValue() == null ? rule.getPointsValue() : cmd.getPointsValue();
        int expectedVersion = cmd.getExpectedLockVersion() == null
                ? rule.getLockVersion() : cmd.getExpectedLockVersion();
        rule.update(cmd.getRuleName() == null ? rule.getRuleName() : cmd.getRuleName(), pointsValue,
                cmd.getSingleLimit(), cmd.getDailyLimit(), cmd.getWeeklyLimit(), cmd.getMonthlyLimit(),
                cmd.getValidDays(), cmd.getValidFrom(), cmd.getValidTo(), targetStatus, operator, now);
        if (pointsRuleRepository.update(rule, expectedVersion) == 0) {
            throw new PointsException(PointsErrorCode.POINTS_VERSION_CONFLICT);
        }
        rule.markUpdated();
        audit(PointsOperationActions.RULE_UPDATE, ruleCode, operator, now, null, rule.getRuleName());
        log.info("积分规则更新成功: ruleCode={}, status={}, expectedVersion={}", ruleCode, targetStatus,
                expectedVersion);
        return PointsAssembler.toRuleResult(rule);
    }

    /**
     * 变更规则启停（乐观锁）。
     *
     * @param ruleCode        规则编码
     * @param status          目标状态
     * @param expectedVersion 期望版本（空则取当前）
     * @param operator        操作者
     * @return 规则结果
     */
    @Transactional(rollbackFor = Exception.class)
    public PointsRuleResult changeStatus(String ruleCode, String status, Integer expectedVersion,
                                         String operator) {
        String code = PointsGuard.requireText(ruleCode, "ruleCode");
        String currentOperator = PointsGuard.requireText(operator, "operator");
        RuleStatus target = parseStatus(status);
        PointsRule rule = pointsRuleRepository.findByRuleCode(code)
                .orElseThrow(() -> new PointsException(PointsErrorCode.POINTS_RULE_NOT_FOUND));
        Instant now = clock.instant();
        if (target == RuleStatus.ENABLED) {
            ensureNoOtherActive(rule.getSceneType(), rule.getSceneValue(), code, now);
        }
        int expected = expectedVersion == null ? rule.getLockVersion() : expectedVersion;
        rule.changeStatus(target, currentOperator, now);
        if (pointsRuleRepository.update(rule, expected) == 0) {
            throw new PointsException(PointsErrorCode.POINTS_VERSION_CONFLICT);
        }
        audit(PointsOperationActions.RULE_STATUS, code, currentOperator, now, null, target.name());
        log.info("积分规则状态变更成功: ruleCode={}, status={}, operator={}", code, target, currentOperator);
        return PointsAssembler.toRuleResult(rule);
    }

    private void ensureNoOtherActive(SceneType sceneType, String sceneValue, String ruleCode, Instant now) {
        Optional<PointsRule> active = pointsRuleRepository.findActiveByScene(sceneType, sceneValue, now);
        if (active.isPresent() && !active.get().getRuleCode().equals(ruleCode)) {
            throw new PointsException(PointsErrorCode.POINTS_RULE_CONFLICT,
                    "场景已存在启用规则: " + active.get().getRuleCode());
        }
    }

    private void audit(String action, String ruleCode, String operator, Instant now, String requestId,
                       String remark) {
        pointsOperationRepository.insert(PointsOperation.builder()
                .operationId(PointsIdGenerator.operationId())
                .action(action)
                .objectType(PointsOperationActions.OBJECT_RULE)
                .objectId(ruleCode)
                .operator(operator)
                .operatedAt(now)
                .result(PointsOperationActions.RESULT_SUCCESS)
                .requestId(requestId)
                .traceId(TraceContext.currentTraceId())
                .remark(remark)
                .build());
    }

    private SceneType parseSceneType(String value) {
        SceneType sceneType = SceneType.parse(value);
        if (sceneType == null) {
            throw PointsException.invalidArgument("sceneType 仅允许 EARN / CONSUME");
        }
        return sceneType;
    }

    private RuleStatus parseStatus(String value) {
        RuleStatus status = RuleStatus.parse(value);
        if (status == null) {
            throw PointsException.invalidArgument("status 仅允许 ENABLED / DISABLED");
        }
        return status;
    }
}
