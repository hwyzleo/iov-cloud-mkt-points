package net.hwyz.iov.cloud.mkt.points.api.service;

import net.hwyz.iov.cloud.framework.common.bean.PageResult;
import net.hwyz.iov.cloud.mkt.points.api.constant.PointsConstants;
import net.hwyz.iov.cloud.mkt.points.api.vo.request.PointsConsumeRequest;
import net.hwyz.iov.cloud.mkt.points.api.vo.request.PointsEarnRequest;
import net.hwyz.iov.cloud.mkt.points.api.vo.request.PointsRefundRequest;
import net.hwyz.iov.cloud.mkt.points.api.vo.response.PointsBalanceResponse;
import net.hwyz.iov.cloud.mkt.points.api.vo.response.PointsConsumeResponse;
import net.hwyz.iov.cloud.mkt.points.api.vo.response.PointsEarnResponse;
import net.hwyz.iov.cloud.mkt.points.api.vo.response.PointsLedgerResponse;
import net.hwyz.iov.cloud.mkt.points.api.vo.response.PointsRefundResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 积分内部服务接口（受信下游调用）。
 * <p>
 * MKT-POINTS-DSN-CR-001 D-007：路径前缀固定 {@code /api/service/points/v1}；
 * 只服务受信服务身份，不接受匿名端直连，也不信任请求体自报操作者。
 * 同步接口成功即余额与流水已落库；失败以平台统一错误包装返回（非 2xx + 错误码）。
 *
 * @author hwyz_leo
 */
@FeignClient(name = PointsConstants.SERVICE_NAME, path = PointsConstants.SERVICE_PATH)
public interface PointsAccountService {

    /**
     * 积分获取
     *
     * @param request 获取请求
     * @return 获取结果
     */
    @PostMapping("/accounts/earn")
    PointsEarnResponse earn(@RequestBody PointsEarnRequest request);

    /**
     * 积分消耗（FIFO）
     *
     * @param request 消耗请求
     * @return 消耗结果
     */
    @PostMapping("/accounts/consume")
    PointsConsumeResponse consume(@RequestBody PointsConsumeRequest request);

    /**
     * 消耗撤销（按原流水回补）
     *
     * @param ledgerId 原消耗流水号
     * @param request  撤销请求
     * @return 撤销结果
     */
    @PostMapping("/accounts/consume/{ledgerId}/refund")
    PointsRefundResponse refund(@PathVariable("ledgerId") String ledgerId,
                                @RequestBody PointsRefundRequest request);

    /**
     * 查询账户余额
     *
     * @param userId     用户标识
     * @param pointsType 点数类型
     * @return 账户余额
     */
    @GetMapping("/accounts/{userId}/balance")
    PointsBalanceResponse balance(@PathVariable("userId") String userId,
                                  @RequestParam("pointsType") String pointsType);

    /**
     * 流水查询（内部对账，物理分页）
     *
     * @param userId    用户标识
     * @param pointsType 点数类型
     * @param direction 方向（可空）
     * @param requestId 幂等键（可空，按请求对账）
     * @param pageNum   页码（从 1 开始）
     * @param pageSize  页大小
     * @return 流水分页
     */
    @GetMapping("/accounts/{userId}/ledgers")
    PageResult<PointsLedgerResponse> ledgers(@PathVariable("userId") String userId,
                                             @RequestParam("pointsType") String pointsType,
                                             @RequestParam(value = "direction", required = false) String direction,
                                             @RequestParam(value = "requestId", required = false) String requestId,
                                             @RequestParam(value = "pageNum", required = false) Integer pageNum,
                                             @RequestParam(value = "pageSize", required = false) Integer pageSize);
}
