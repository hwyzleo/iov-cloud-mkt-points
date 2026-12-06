package net.hwyz.iov.cloud.mkt.points.service.adapter.web.controller.mpt;

import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.framework.common.bean.ApiResponse;
import net.hwyz.iov.cloud.framework.common.bean.PageResult;
import net.hwyz.iov.cloud.framework.security.annotation.RequiresPermissions;
import net.hwyz.iov.cloud.framework.web.controller.BaseController;
import net.hwyz.iov.cloud.framework.web.util.PageUtil;
import net.hwyz.iov.cloud.mkt.points.service.adapter.web.assembler.PointsWebAssembler;
import net.hwyz.iov.cloud.mkt.points.service.adapter.web.vo.response.PointsLedgerResponse;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsLedgerResult;
import net.hwyz.iov.cloud.mkt.points.service.application.service.PointsLedgerQueryAppService;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.LedgerDirection;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.PointsType;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsException;
import net.hwyz.iov.cloud.mkt.points.service.common.util.PointsGuard;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsLedgerSearchCriteria;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

/**
 * 积分流水管理 API（US-004 / US-009）。
 * <p>
 * 物理分页、只读；查询不改变任何余额状态。
 *
 * @author hwyz_leo
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/mpt/points/v1/ledgers")
public class MptPointsLedgerController extends BaseController {

    private final PointsLedgerQueryAppService pointsLedgerQueryAppService;

    /**
     * 流水列表（物理分页）。
     *
     * @param userId      用户标识（精确）
     * @param pointsType  点数类型
     * @param direction   方向
     * @param sourceType  获取场景
     * @param consumeType 消耗场景
     * @param requestId   幂等键
     * @param bizId       业务标识
     * @param beginTime   起始时间（UTC）
     * @param endTime     截止时间（UTC）
     * @return 流水分页
     */
    @RequiresPermissions("mkt:points:ledger:query")
    @GetMapping("/list")
    public ApiResponse<PageResult<PointsLedgerResponse>> list(
            @RequestParam(value = "userId", required = false) String userId,
            @RequestParam(value = "pointsType", required = false) String pointsType,
            @RequestParam(value = "direction", required = false) String direction,
            @RequestParam(value = "sourceType", required = false) String sourceType,
            @RequestParam(value = "consumeType", required = false) String consumeType,
            @RequestParam(value = "requestId", required = false) String requestId,
            @RequestParam(value = "bizId", required = false) String bizId,
            @RequestParam(value = "beginTime", required = false) Instant beginTime,
            @RequestParam(value = "endTime", required = false) Instant endTime) {
        startPage();
        List<PointsLedgerResult> results = pointsLedgerQueryAppService.search(PointsLedgerSearchCriteria.builder()
                .userId(PointsGuard.optionalText(userId, "userId"))
                .pointsType(parsePointsType(pointsType))
                .direction(parseDirection(direction))
                .sourceType(PointsGuard.optionalText(sourceType, "sourceType"))
                .consumeType(PointsGuard.optionalText(consumeType, "consumeType"))
                .requestId(PointsGuard.optionalText(requestId, "requestId"))
                .bizId(PointsGuard.optionalText(bizId, "bizId"))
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

    private LedgerDirection parseDirection(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        LedgerDirection direction = LedgerDirection.parse(value);
        if (direction == null) {
            throw PointsException.invalidArgument("direction 不合法");
        }
        return direction;
    }
}
