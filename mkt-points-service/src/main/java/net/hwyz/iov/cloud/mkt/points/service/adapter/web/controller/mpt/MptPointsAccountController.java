package net.hwyz.iov.cloud.mkt.points.service.adapter.web.controller.mpt;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.framework.common.bean.ApiResponse;
import net.hwyz.iov.cloud.framework.common.bean.PageResult;
import net.hwyz.iov.cloud.framework.security.annotation.RequiresPermissions;
import net.hwyz.iov.cloud.framework.web.controller.BaseController;
import net.hwyz.iov.cloud.framework.web.util.PageUtil;
import net.hwyz.iov.cloud.mkt.points.service.adapter.web.assembler.PointsWebAssembler;
import net.hwyz.iov.cloud.mkt.points.service.adapter.web.support.OperatorResolver;
import net.hwyz.iov.cloud.mkt.points.service.adapter.web.vo.request.PointsAccountStatusRequest;
import net.hwyz.iov.cloud.mkt.points.service.adapter.web.vo.response.PointsAccountResponse;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.cmd.PointsAccountStatusCmd;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsAccountResult;
import net.hwyz.iov.cloud.mkt.points.service.application.service.PointsAccountQueryAppService;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.AccountStatus;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.PointsType;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsException;
import net.hwyz.iov.cloud.mkt.points.service.common.util.PointsGuard;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsAccountSearchCriteria;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 积分账户管理 API（D-001 / D-006 / US-009）。
 *
 * @author hwyz_leo
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/mpt/points/v1/accounts")
public class MptPointsAccountController extends BaseController {

    private final PointsAccountQueryAppService pointsAccountQueryAppService;

    /**
     * 账户列表（物理分页）。
     *
     * @param userId     用户标识（模糊）
     * @param pointsType 点数类型
     * @param status     账户状态
     * @return 账户分页
     */
    @RequiresPermissions("mkt:points:account:query")
    @GetMapping("/list")
    public ApiResponse<PageResult<PointsAccountResponse>> list(
            @RequestParam(value = "userId", required = false) String userId,
            @RequestParam(value = "pointsType", required = false) String pointsType,
            @RequestParam(value = "status", required = false) String status) {
        startPage();
        PointsType type = pointsType == null || pointsType.isBlank() ? null : PointsType.parse(pointsType);
        if (pointsType != null && !pointsType.isBlank() && type == null) {
            throw PointsException.invalidArgument("pointsType 不合法");
        }
        AccountStatus accountStatus = status == null || status.isBlank()
                ? null : AccountStatus.parse(status);
        if (status != null && !status.isBlank() && accountStatus == null) {
            throw PointsException.invalidArgument("status 仅允许 ENABLED / FROZEN");
        }
        List<PointsAccountResult> results = pointsAccountQueryAppService.search(
                PointsAccountSearchCriteria.builder()
                        .userId(PointsGuard.optionalText(userId, "userId"))
                        .pointsType(type)
                        .status(accountStatus)
                        .build());
        return ApiResponse.ok(getPageResult(PageUtil.convert(results,
                PointsWebAssembler::toAccountResponse)));
    }

    /**
     * 单账户详情（余额、累计、状态、维度）。
     *
     * @param userId     用户标识
     * @param pointsType 点数类型
     * @return 账户
     */
    @RequiresPermissions("mkt:points:account:query")
    @GetMapping("/{userId}")
    public ApiResponse<PointsAccountResponse> detail(@PathVariable("userId") String userId,
                                                     @RequestParam(value = "pointsType", required = false)
                                                     String pointsType) {
        return ApiResponse.ok(PointsWebAssembler.toAccountResponse(
                pointsAccountQueryAppService.balance(userId, pointsType)));
    }

    /**
     * 冻结/解冻账户。
     *
     * @param userId  用户标识
     * @param request 状态请求
     * @return 账户
     */
    @RequiresPermissions("mkt:points:account:status")
    @PutMapping("/{userId}/status")
    public ApiResponse<PointsAccountResponse> changeStatus(@PathVariable("userId") String userId,
                                                           @RequestBody @Valid
                                                           PointsAccountStatusRequest request) {
        return ApiResponse.ok(PointsWebAssembler.toAccountResponse(
                pointsAccountQueryAppService.changeStatus(PointsAccountStatusCmd.builder()
                        .userId(userId)
                        .pointsType(request.getPointsType())
                        .status(request.getStatus())
                        .expectedLockVersion(request.getExpectedLockVersion())
                        .operator(OperatorResolver.currentOperator())
                        .build())));
    }
}
