package net.hwyz.iov.cloud.mkt.points.service.adapter.web.controller.service;

import com.github.pagehelper.PageHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.framework.common.bean.PageResult;
import net.hwyz.iov.cloud.framework.web.util.PageUtil;
import net.hwyz.iov.cloud.mkt.points.api.constant.PointsConstants;
import net.hwyz.iov.cloud.mkt.points.api.service.PointsAccountService;
import net.hwyz.iov.cloud.mkt.points.api.vo.request.PointsConsumeRequest;
import net.hwyz.iov.cloud.mkt.points.api.vo.request.PointsEarnRequest;
import net.hwyz.iov.cloud.mkt.points.api.vo.request.PointsRefundRequest;
import net.hwyz.iov.cloud.mkt.points.api.vo.response.PointsBalanceResponse;
import net.hwyz.iov.cloud.mkt.points.api.vo.response.PointsConsumeResponse;
import net.hwyz.iov.cloud.mkt.points.api.vo.response.PointsEarnResponse;
import net.hwyz.iov.cloud.mkt.points.api.vo.response.PointsLedgerResponse;
import net.hwyz.iov.cloud.mkt.points.api.vo.response.PointsRefundResponse;
import net.hwyz.iov.cloud.mkt.points.service.adapter.web.assembler.PointsWebAssembler;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.cmd.PointsConsumeCmd;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.cmd.PointsEarnCmd;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.cmd.PointsRefundCmd;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsAccountResult;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsConsumeResult;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsEarnResult;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsLedgerResult;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsRefundResult;
import net.hwyz.iov.cloud.mkt.points.service.application.service.PointsAccountQueryAppService;
import net.hwyz.iov.cloud.mkt.points.service.application.service.PointsConsumeAppService;
import net.hwyz.iov.cloud.mkt.points.service.application.service.PointsEarnAppService;
import net.hwyz.iov.cloud.mkt.points.service.application.service.PointsLedgerQueryAppService;
import net.hwyz.iov.cloud.mkt.points.service.application.service.PointsRefundAppService;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.LedgerDirection;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.PointsType;
import net.hwyz.iov.cloud.mkt.points.service.common.util.PointsGuard;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsLedgerSearchCriteria;
import net.hwyz.iov.cloud.mkt.points.service.infrastructure.config.PointsProperties;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 积分内部服务接口实现（受信下游调用，D-007）。
 * <p>
 * 成功即余额与流水已落库；失败由 {@code PointsExceptionHandler} 映射为明确错误码，
 * 不返回伪成功。内部接口不信任请求体自报操作者。
 *
 * @author hwyz_leo
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping(PointsConstants.SERVICE_PATH)
public class ServicePointsController implements PointsAccountService {

    private final PointsEarnAppService pointsEarnAppService;
    private final PointsConsumeAppService pointsConsumeAppService;
    private final PointsRefundAppService pointsRefundAppService;
    private final PointsAccountQueryAppService pointsAccountQueryAppService;
    private final PointsLedgerQueryAppService pointsLedgerQueryAppService;
    private final PointsProperties pointsProperties;

    @Override
    public PointsEarnResponse earn(PointsEarnRequest request) {
        PointsEarnResult result = pointsEarnAppService.earn(PointsEarnCmd.builder()
                .userId(request.getUserId())
                .pointsType(request.getPointsType())
                .sourceType(request.getSourceType())
                .amount(request.getAmount())
                .requestId(request.getRequestId())
                .bizId(request.getBizId())
                .build());
        return PointsEarnResponse.builder()
                .ledgerId(result.getLedgerId())
                .entryId(result.getEntryId())
                .userId(result.getUserId())
                .pointsType(result.getPointsType())
                .amount(result.getAmount())
                .balanceAfter(result.getBalanceAfter())
                .expireAt(result.getExpireAt())
                .occurredAt(result.getOccurredAt())
                .build();
    }

    @Override
    public PointsConsumeResponse consume(PointsConsumeRequest request) {
        PointsConsumeResult result = pointsConsumeAppService.consume(PointsConsumeCmd.builder()
                .userId(request.getUserId())
                .pointsType(request.getPointsType())
                .consumeType(request.getConsumeType())
                .amount(request.getAmount())
                .requestId(request.getRequestId())
                .bizId(request.getBizId())
                .build());
        return PointsConsumeResponse.builder()
                .ledgerId(result.getLedgerId())
                .userId(result.getUserId())
                .pointsType(result.getPointsType())
                .amount(result.getAmount())
                .balanceAfter(result.getBalanceAfter())
                .occurredAt(result.getOccurredAt())
                .build();
    }

    @Override
    public PointsRefundResponse refund(String ledgerId, PointsRefundRequest request) {
        PointsRefundResult result = pointsRefundAppService.refund(PointsRefundCmd.builder()
                .ledgerId(ledgerId)
                .userId(request.getUserId())
                .pointsType(request.getPointsType())
                .requestId(request.getRequestId())
                .bizId(request.getBizId())
                .reason(request.getReason())
                .build());
        return PointsRefundResponse.builder()
                .ledgerId(result.getLedgerId())
                .refLedgerId(result.getRefLedgerId())
                .userId(result.getUserId())
                .pointsType(result.getPointsType())
                .amount(result.getAmount())
                .balanceAfter(result.getBalanceAfter())
                .occurredAt(result.getOccurredAt())
                .build();
    }

    @Override
    public PointsBalanceResponse balance(String userId, String pointsType) {
        PointsAccountResult result = pointsAccountQueryAppService.balance(userId, pointsType);
        return PointsWebAssembler.toBalanceApiResponse(result);
    }

    @Override
    public PageResult<PointsLedgerResponse> ledgers(String userId, String pointsType, String direction,
                                                    String requestId, Integer pageNum, Integer pageSize) {
        int page = PointsGuard.pageNum(pageNum, 1);
        int size = PointsGuard.pageSize(pageSize, pointsProperties.getPageSizeDefault(),
                pointsProperties.getPageSizeMax());
        PageHelper.startPage(page, size);
        List<PointsLedgerResult> results = pointsLedgerQueryAppService.search(PointsLedgerSearchCriteria.builder()
                .userId(PointsGuard.requireText(userId, "userId"))
                .pointsType(requirePointsType(pointsType))
                .direction(parseDirection(direction))
                .requestId(PointsGuard.optionalText(requestId, "requestId"))
                .build());
        List<PointsLedgerResponse> items = PageUtil.convert(results,
                PointsWebAssembler::toApiLedgerResponse);
        PageResult<PointsLedgerResponse> pageResult = PageUtil.getPageResult(items);
        pageResult.setPage(page - 1);
        pageResult.setSize(size);
        return pageResult;
    }

    private PointsType requirePointsType(String value) {
        PointsType pointsType = PointsType.parse(value);
        if (pointsType == null) {
            throw net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsException
                    .invalidArgument("pointsType 不合法");
        }
        return pointsType;
    }

    private LedgerDirection parseDirection(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        LedgerDirection direction = LedgerDirection.parse(value);
        if (direction == null) {
            throw net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsException
                    .invalidArgument("direction 不合法");
        }
        return direction;
    }
}
