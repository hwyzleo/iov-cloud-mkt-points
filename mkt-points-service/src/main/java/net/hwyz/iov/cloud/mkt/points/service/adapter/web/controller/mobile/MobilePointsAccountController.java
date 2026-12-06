package net.hwyz.iov.cloud.mkt.points.service.adapter.web.controller.mobile;

import com.github.pagehelper.PageHelper;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.framework.common.bean.ApiResponse;
import net.hwyz.iov.cloud.framework.common.bean.PageResult;
import net.hwyz.iov.cloud.framework.security.annotation.RequiresLogin;
import net.hwyz.iov.cloud.framework.web.context.SecurityContextHolder;
import net.hwyz.iov.cloud.framework.web.util.PageUtil;
import net.hwyz.iov.cloud.mkt.points.service.adapter.web.assembler.PointsWebAssembler;
import net.hwyz.iov.cloud.mkt.points.service.adapter.web.vo.response.PointsAccountResponse;
import net.hwyz.iov.cloud.mkt.points.service.adapter.web.vo.response.PointsLedgerResponse;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsAccountResult;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsLedgerResult;
import net.hwyz.iov.cloud.mkt.points.service.application.service.PointsAccountQueryAppService;
import net.hwyz.iov.cloud.mkt.points.service.application.service.PointsLedgerQueryAppService;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.LedgerDirection;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.PointsType;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsErrorCode;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsException;
import net.hwyz.iov.cloud.mkt.points.service.common.util.PointsGuard;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsLedgerSearchCriteria;
import net.hwyz.iov.cloud.mkt.points.service.infrastructure.config.PointsProperties;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 积分手机端 API（App 用户查询本人积分）。
 * <p>
 * 账户标识只取登录上下文（{@link SecurityContextHolder#getUserId()}），
 * 不接受客户端自报 userId，避免越权查询他人积分；
 * 未登录由 {@code @RequiresLogin} 与异常处理器统一返回 401。
 *
 * @author hwyz_leo
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/mobile/points/v1")
public class MobilePointsAccountController {

    private final PointsAccountQueryAppService pointsAccountQueryAppService;
    private final PointsLedgerQueryAppService pointsLedgerQueryAppService;
    private final PointsProperties pointsProperties;

    /**
     * 我的积分（余额、累计获取/消耗、状态）。
     *
     * @return 本人积分账户
     */
    @RequiresLogin
    @GetMapping("/accounts/my")
    public ApiResponse<PointsAccountResponse> myAccount() {
        PointsAccountResult result = pointsAccountQueryAppService.balance(currentUserId(),
                PointsType.POINTS.name());
        return ApiResponse.ok(PointsWebAssembler.toAccountResponse(result));
    }

    /**
     * 我的积分流水（物理分页，按发生时间倒序）。
     *
     * @param direction 方向（可空：全部）
     * @param page      页码（从 0 开始）
     * @param size      页大小
     * @return 流水分页
     */
    @RequiresLogin
    @GetMapping("/accounts/my/ledgers")
    public ApiResponse<PageResult<PointsLedgerResponse>> myLedgers(
            @RequestParam(value = "direction", required = false) String direction,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size) {
        String userId = currentUserId();
        int pageNum = PointsGuard.pageNum(page == null ? 1 : page + 1, 1);
        int pageSize = PointsGuard.pageSize(size, pointsProperties.getPageSizeDefault(),
                pointsProperties.getPageSizeMax());
        PageHelper.startPage(pageNum, pageSize);
        List<PointsLedgerResult> results = pointsLedgerQueryAppService.search(
                PointsLedgerSearchCriteria.builder()
                        .userId(userId)
                        .pointsType(PointsType.POINTS)
                        .direction(parseDirection(direction))
                        .build());
        List<PointsLedgerResponse> items = PageUtil.convert(results,
                PointsWebAssembler::toLedgerResponse);
        PageResult<PointsLedgerResponse> pageResult = PageUtil.getPageResult(items);
        pageResult.setPage(pageNum - 1);
        pageResult.setSize(pageSize);
        return ApiResponse.ok(pageResult);
    }

    private String currentUserId() {
        String userId = SecurityContextHolder.getUserId();
        if (userId == null || userId.trim().isEmpty()) {
            throw new PointsException(PointsErrorCode.POINTS_UNAUTHENTICATED);
        }
        return userId;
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
