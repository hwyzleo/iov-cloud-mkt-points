package net.hwyz.iov.cloud.mkt.points.service.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.points.service.application.assembler.PointsAssembler;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.cmd.PointsAccountStatusCmd;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsAccountResult;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.AccountStatus;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.PointsOperationActions;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.PointsType;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsErrorCode;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsException;
import net.hwyz.iov.cloud.mkt.points.service.common.util.PointsGuard;
import net.hwyz.iov.cloud.mkt.points.service.common.util.PointsPageMapper;
import net.hwyz.iov.cloud.mkt.points.service.common.util.PointsIdGenerator;
import net.hwyz.iov.cloud.mkt.points.service.common.util.TraceContext;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsAccount;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsAccountSearchCriteria;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsOperation;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsAccountRepository;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsOperationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

/**
 * 积分账户查询与状态管理应用服务（D-001 / D-006）。
 * <p>
 * 查询不自动开户：账户不存在时明确返回 ACCOUNT_NOT_FOUND（初始化无账户时不得隐式生成）。
 *
 * @author hwyz_leo
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PointsAccountQueryAppService {

    private final PointsAccountRepository pointsAccountRepository;
    private final PointsOperationRepository pointsOperationRepository;
    private final Clock clock;

    /**
     * 查询余额。
     *
     * @param userId     用户标识
     * @param pointsType 点数类型
     * @return 账户
     */
    public PointsAccountResult balance(String userId, String pointsType) {
        String id = PointsGuard.requireText(userId, "userId");
        PointsType type = requirePointsType(pointsType);
        PointsAccount account = pointsAccountRepository.findByUserAndType(id, type)
                .orElseThrow(() -> new PointsException(PointsErrorCode.POINTS_ACCOUNT_NOT_FOUND));
        return PointsAssembler.toAccountResult(account);
    }

    /**
     * 条件检索账户（物理分页）。
     *
     * @param criteria 检索条件
     * @return 账户列表
     */
    public List<PointsAccountResult> search(PointsAccountSearchCriteria criteria) {
        return PointsPageMapper.map(pointsAccountRepository.search(criteria), PointsAssembler::toAccountResult);
    }

    /**
     * 冻结/解冻账户。
     *
     * @param cmd 状态变更命令
     * @return 账户
     */
    @Transactional(rollbackFor = Exception.class)
    public PointsAccountResult changeStatus(PointsAccountStatusCmd cmd) {
        String userId = PointsGuard.requireText(cmd.getUserId(), "userId");
        PointsType pointsType = requirePointsType(cmd.getPointsType());
        AccountStatus target = AccountStatus.parse(cmd.getStatus());
        if (target == null) {
            throw PointsException.invalidArgument("status 仅允许 ENABLED / FROZEN");
        }
        String operator = PointsGuard.requireText(cmd.getOperator(), "operator");
        PointsAccount account = pointsAccountRepository.lockOrOpen(userId, pointsType, operator, clock.instant());
        int expected = cmd.getExpectedLockVersion() == null
                ? account.getLockVersion() : cmd.getExpectedLockVersion();
        account.changeStatus(target, operator, clock.instant());
        if (pointsAccountRepository.update(account, expected) == 0) {
            throw new PointsException(PointsErrorCode.POINTS_VERSION_CONFLICT);
        }
        account.markUpdated();
        Instant now = clock.instant();
        pointsOperationRepository.insert(PointsOperation.builder()
                .operationId(PointsIdGenerator.operationId())
                .action(target == AccountStatus.FROZEN
                        ? PointsOperationActions.FREEZE : PointsOperationActions.UNFREEZE)
                .objectType(PointsOperationActions.OBJECT_ACCOUNT)
                .objectId(userId + ":" + pointsType.name())
                .operator(operator)
                .operatedAt(now)
                .result(PointsOperationActions.RESULT_SUCCESS)
                .traceId(TraceContext.currentTraceId())
                .remark(target.name())
                .build());
        log.info("积分账户状态变更: userId={}, pointsType={}, status={}, operator={}",
                userId, pointsType, target, operator);
        return PointsAssembler.toAccountResult(account);
    }

    private PointsType requirePointsType(String value) {
        PointsType pointsType = PointsType.parse(value);
        if (pointsType == null) {
            throw PointsException.invalidArgument("pointsType 不合法");
        }
        return pointsType;
    }
}
