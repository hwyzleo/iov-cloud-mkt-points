package net.hwyz.iov.cloud.mkt.points.service.adapter.web.controller.mpt;

import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.framework.common.bean.ApiResponse;
import net.hwyz.iov.cloud.framework.common.bean.PageResult;
import net.hwyz.iov.cloud.framework.security.annotation.RequiresPermissions;
import net.hwyz.iov.cloud.framework.web.controller.BaseController;
import net.hwyz.iov.cloud.framework.web.util.PageUtil;
import net.hwyz.iov.cloud.mkt.points.service.adapter.web.assembler.PointsWebAssembler;
import net.hwyz.iov.cloud.mkt.points.service.adapter.web.support.OperatorResolver;
import net.hwyz.iov.cloud.mkt.points.service.adapter.web.vo.request.PointsExpireRunRequest;
import net.hwyz.iov.cloud.mkt.points.service.adapter.web.vo.response.PointsExpireResponse;
import net.hwyz.iov.cloud.mkt.points.service.adapter.web.vo.response.PointsLedgerResponse;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.cmd.PointsExpireRunCmd;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsLedgerResult;
import net.hwyz.iov.cloud.mkt.points.service.application.service.PointsExpireAppService;
import net.hwyz.iov.cloud.mkt.points.service.application.service.PointsLedgerQueryAppService;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.LedgerDirection;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.PointsType;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsException;
import net.hwyz.iov.cloud.mkt.points.service.common.util.PointsGuard;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsLedgerSearchCriteria;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

/**
 * 到期清算 API（D-005 / US-006 / US-009）。
 *
 * @author hwyz_leo
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/mpt/points/v1/expirations")
public class MptPointsExpireController extends BaseController {

    private final PointsExpireAppService pointsExpireAppService;
    private final PointsLedgerQueryAppService pointsLedgerQueryAppService;

    /**
     * 手动触发一批到期清算。
     *
     * @param request 触发请求
     * @return 清算结果
     */
    @RequiresPermissions("mkt:points:expire:run")
    @PostMapping("/run")
    public ApiResponse<PointsExpireResponse> run(@RequestBody PointsExpireRunRequest request) {
        return ApiResponse.ok(PointsWebAssembler.toExpireResponse(
                pointsExpireAppService.trigger(PointsExpireRunCmd.builder()
                        .batchSize(request.getBatchSize())
                        .operator(OperatorResolver.currentOperator())
                        .build())));
    }

    /**
     * 到期清算记录（EXPIRE 流水，物理分页）。
     *
     * @param userId     用户标识（可空）
     * @param pointsType 点数类型
     * @param beginTime  起始时间（UTC）
     * @param endTime    截止时间（UTC）
     * @return 清算记录分页
     */
    @RequiresPermissions("mkt:points:ledger:query")
    @GetMapping("/list")
    public ApiResponse<PageResult<PointsLedgerResponse>> list(
            @RequestParam(value = "userId", required = false) String userId,
            @RequestParam(value = "pointsType", required = false) String pointsType,
            @RequestParam(value = "beginTime", required = false) Instant beginTime,
            @RequestParam(value = "endTime", required = false) Instant endTime) {
        startPage();
        List<PointsLedgerResult> results = pointsLedgerQueryAppService.search(PointsLedgerSearchCriteria.builder()
                .userId(PointsGuard.optionalText(userId, "userId"))
                .pointsType(parsePointsType(pointsType))
                .direction(LedgerDirection.EXPIRE)
                .beginTime(beginTime)
                .endTime(endTime)
                .build());
        return ApiResponse.ok(getPageResult(PageUtil.convert(results,
                PointsWebAssembler::toLedgerResponse)));
    }

    private PointsType parsePointsType(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        PointsType pointsType = PointsType.parse(value);
        if (pointsType == null) {
            throw PointsException.invalidArgument("pointsType 不合法");
        }
        return pointsType;
    }
}
