package net.hwyz.iov.cloud.mkt.points.service.adapter.web.support;

import net.hwyz.iov.cloud.framework.security.util.SecurityUtils;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsErrorCode;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsException;

/**
 * 操作人解析：身份只取安全上下文，不信任请求体自报操作人。
 *
 * @author hwyz_leo
 */
public final class OperatorResolver {

    private OperatorResolver() {
    }

    /**
     * 当前操作人（管理后台登录用户名，退化到用户 ID）。
     *
     * @return 操作人
     */
    public static String currentOperator() {
        String username = SecurityUtils.getUsername();
        if (username != null && !username.trim().isEmpty()) {
            return username;
        }
        Long userId = SecurityUtils.getUserId();
        if (userId != null) {
            return String.valueOf(userId);
        }
        throw new PointsException(PointsErrorCode.POINTS_UNAUTHENTICATED);
    }
}
