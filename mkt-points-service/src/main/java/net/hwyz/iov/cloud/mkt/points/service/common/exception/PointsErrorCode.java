package net.hwyz.iov.cloud.mkt.points.service.common.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import net.hwyz.iov.cloud.framework.common.exception.ErrorCode;

/**
 * MKT-POINTS 积分域错误码（MKT-POINTS-DSN-CR-001 D-008，107000 段）。
 * <p>
 * 与 MKT-COMM(104000)、MKT-CMS(105000)、MKT-MALL(106000) 段不冲突；
 * 认证/授权失败同时保留独立语义，便于网关与服务端映射 HTTP 状态。
 *
 * @author hwyz_leo
 */
@Getter
@AllArgsConstructor
public enum PointsErrorCode implements ErrorCode {

    /**
     * 参数、金额非正、场景不合法、requestId 缺失
     */
    POINTS_INVALID_ARGUMENT("107000", "积分参数校验失败"),

    /**
     * 场景未匹配到任何规则
     */
    POINTS_RULE_NOT_FOUND("107001", "未匹配到积分规则"),

    /**
     * 规则已停用或不在有效期
     */
    POINTS_RULE_DISABLED("107002", "积分规则已停用或不在有效期"),

    /**
     * 超过单次或周期上限
     */
    POINTS_LIMIT_EXCEEDED("107003", "超过积分单次或周期上限"),

    /**
     * 余额不足（整体拒绝，不部分扣减）
     */
    POINTS_INSUFFICIENT_BALANCE("107004", "积分余额不足"),

    /**
     * 账户不存在
     */
    POINTS_ACCOUNT_NOT_FOUND("107005", "积分账户不存在"),

    /**
     * 账户已冻结
     */
    POINTS_ACCOUNT_FROZEN("107006", "积分账户已冻结"),

    /**
     * 同一 requestId 对应不同命令
     */
    POINTS_IDEMPOTENCY_CONFLICT("107007", "幂等标识对应不同命令"),

    /**
     * 乐观锁冲突
     */
    POINTS_VERSION_CONFLICT("107008", "积分数据版本冲突"),

    /**
     * 数据源异常，不返回部分结果
     */
    POINTS_TEMPORARILY_UNAVAILABLE("107009", "积分服务暂不可用"),

    /**
     * 同一场景已存在启用规则
     */
    POINTS_RULE_CONFLICT("107010", "该场景已存在启用规则"),

    /**
     * 缺少登录身份
     */
    POINTS_UNAUTHENTICATED("107011", "请先登录"),

    /**
     * 无权限或缺少操作者身份
     */
    POINTS_NO_PERMISSION("107012", "无权限执行该操作");

    private final String code;
    private final String message;
}
