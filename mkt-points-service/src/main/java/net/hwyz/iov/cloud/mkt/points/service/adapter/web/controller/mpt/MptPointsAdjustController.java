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
import net.hwyz.iov.cloud.mkt.points.service.adapter.web.vo.request.PointsAdjustRequest;
import net.hwyz.iov.cloud.mkt.points.service.adapter.web.vo.response.PointsAdjustResponse;
import net.hwyz.iov.cloud.mkt.points.service.adapter.web.vo.response.PointsOperationResponse;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.cmd.PointsAdjustCmd;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsAdjustResult;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsOperationResult;
import net.hwyz.iov.cloud.mkt.points.service.application.service.PointsAdjustAppService;
import net.hwyz.iov.cloud.mkt.points.service.application.service.PointsOperationQueryAppService;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.LedgerDirection;
import net.hwyz.iov.cloud.mkt.points.service.common.util.PointsGuard;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsOperationSearchCriteria;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

/**
 * 人工调整 API（D-006 / US-007 / US-009）。
 *
 * @author hwyz_leo
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/mpt/points/v1/adjustments")
public class MptPointsAdjustController extends BaseController {

    private final PointsAdjustAppService pointsAdjustAppService;
    private final PointsOperationQueryAppService pointsOperationQueryAppService;

    /**
     * 人工发放（ADJUST_GRANT）。
     *
     * @param request 调整请求
     * @return 调整结果
     */
    @RequiresPermissions("mkt:points:adjust:grant")
    @PostMapping("/grant")
    public ApiResponse<PointsAdjustResponse> grant(@RequestBody @Valid PointsAdjustRequest request) {
        return ApiResponse.ok(PointsWebAssembler.toAdjustResponse(
                pointsAdjustAppService.adjust(toCmd(request, LedgerDirection.ADJUST_GRANT))));
    }

    /**
     * 人工扣减（ADJUST_DEDUCT，余额不得为负）。
     *
     * @param request 调整请求
     * @return 调整结果
     */
    @RequiresPermissions("mkt:points:adjust:deduct")
    @PostMapping("/deduct")
    public ApiResponse<PointsAdjustResponse> deduct(@RequestBody @Valid PointsAdjustRequest request) {
        return ApiResponse.ok(PointsWebAssembler.toAdjustResponse(
                pointsAdjustAppService.adjust(toCmd(request, LedgerDirection.ADJUST_DEDUCT))));
    }

    /**
     * 人工调整记录（物理分页）。
     *
     * @param operator  操作者（可空）
     * @param beginTime 起始时间（UTC）
     * @param endTime   截止时间（UTC）
     * @return 操作记录分页
     */
    @RequiresPermissions("mkt:points:ledger:query")
    @GetMapping("/list")
    public ApiResponse<PageResult<PointsOperationResponse>> list(
            @RequestParam(value = "operator", required = false) String operator,
            @RequestParam(value = "beginTime", required = false) Instant beginTime,
            @RequestParam(value = "endTime", required = false) Instant endTime) {
        startPage();
        List<PointsOperationResult> results = pointsOperationQueryAppService.search(
                PointsOperationSearchCriteria.builder()
                        .actions(List.of(LedgerDirection.ADJUST_GRANT.name(),
                                LedgerDirection.ADJUST_DEDUCT.name()))
                        .operator(PointsGuard.optionalText(operator, "operator"))
                        .beginTime(beginTime)
                        .endTime(endTime)
                        .build());
        return ApiResponse.ok(getPageResult(PageUtil.convert(results,
                PointsWebAssembler::toOperationResponse)));
    }

    private PointsAdjustCmd toCmd(PointsAdjustRequest request, LedgerDirection action) {
        return PointsAdjustCmd.builder()
                .userId(request.getUserId())
                .pointsType(request.getPointsType())
                .action(action.name())
                .amount(request.getAmount())
                .requestId(request.getRequestId())
                .bizId(request.getBizId())
                .reason(request.getReason())
                .operator(OperatorResolver.currentOperator())
                .build();
    }
}
