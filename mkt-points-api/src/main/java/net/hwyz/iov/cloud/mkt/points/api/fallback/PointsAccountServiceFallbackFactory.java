package net.hwyz.iov.cloud.mkt.points.api.fallback;

import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.framework.common.bean.PageResult;
import net.hwyz.iov.cloud.mkt.points.api.service.PointsAccountService;
import net.hwyz.iov.cloud.mkt.points.api.vo.request.PointsConsumeRequest;
import net.hwyz.iov.cloud.mkt.points.api.vo.request.PointsEarnRequest;
import net.hwyz.iov.cloud.mkt.points.api.vo.request.PointsRefundRequest;
import net.hwyz.iov.cloud.mkt.points.api.vo.response.PointsBalanceResponse;
import net.hwyz.iov.cloud.mkt.points.api.vo.response.PointsConsumeResponse;
import net.hwyz.iov.cloud.mkt.points.api.vo.response.PointsEarnResponse;
import net.hwyz.iov.cloud.mkt.points.api.vo.response.PointsLedgerResponse;
import net.hwyz.iov.cloud.mkt.points.api.vo.response.PointsRefundResponse;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * 积分内部服务降级处理。
 * <p>
 * MKT-POINTS-DSN-CR-001 D-007/AC-032：降级不返回伪成功——积分变动失败必须抛异常，
 * 由调用方按自身补偿策略处理，禁止以默认值伪装为积分服务已确认。
 *
 * @author hwyz_leo
 */
@Slf4j
@Component
public class PointsAccountServiceFallbackFactory implements FallbackFactory<PointsAccountService> {

    @Override
    public PointsAccountService create(Throwable throwable) {
        return new PointsAccountService() {

            @Override
            public PointsEarnResponse earn(PointsEarnRequest request) {
                throw unavailable("积分获取", request == null ? null : request.getRequestId(), throwable);
            }

            @Override
            public PointsConsumeResponse consume(PointsConsumeRequest request) {
                throw unavailable("积分消耗", request == null ? null : request.getRequestId(), throwable);
            }

            @Override
            public PointsRefundResponse refund(String ledgerId, PointsRefundRequest request) {
                log.error("消耗撤销失败: ledgerId={}, requestId={}, cause={}",
                        ledgerId, request == null ? null : request.getRequestId(), throwable.getMessage());
                return throwRefund(throwable);
            }

            @Override
            public PointsBalanceResponse balance(String userId, String pointsType) {
                log.error("查询积分余额失败: userId={}, pointsType={}, cause={}",
                        userId, pointsType, throwable.getMessage());
                throw new IllegalStateException("查询积分余额失败，积分服务未返回可用结果", throwable);
            }

            @Override
            public PageResult<PointsLedgerResponse> ledgers(String userId, String pointsType, String direction,
                                                            String requestId, Integer pageNum, Integer pageSize) {
                log.error("查询积分流水失败: userId={}, pointsType={}, requestId={}, cause={}",
                        userId, pointsType, requestId, throwable.getMessage());
                throw new IllegalStateException("查询积分流水失败，积分服务未返回可用结果", throwable);
            }
        };
    }

    private IllegalStateException unavailable(String action, String requestId, Throwable throwable) {
        log.error("{}失败: requestId={}, cause={}", action, requestId, throwable.getMessage());
        return new IllegalStateException(action + "失败，积分服务未确认结果", throwable);
    }

    private PointsRefundResponse throwRefund(Throwable throwable) {
        throw new IllegalStateException("消耗撤销失败，积分服务未确认结果", throwable);
    }
}
