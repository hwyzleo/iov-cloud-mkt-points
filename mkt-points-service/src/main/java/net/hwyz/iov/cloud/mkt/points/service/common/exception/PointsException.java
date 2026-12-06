package net.hwyz.iov.cloud.mkt.points.service.common.exception;

import net.hwyz.iov.cloud.framework.common.exception.BusinessException;
import net.hwyz.iov.cloud.framework.common.exception.ErrorCode;

/**
 * 积分域业务异常。
 *
 * @author hwyz_leo
 */
public class PointsException extends BusinessException {

    private static final long serialVersionUID = 1L;

    public PointsException(ErrorCode errorCode) {
        super(errorCode);
    }

    public PointsException(ErrorCode errorCode, String detail) {
        super(errorCode, detail);
    }

    /**
     * 便捷构造：参数校验失败。
     *
     * @param detail 明细
     * @return 异常
     */
    public static PointsException invalidArgument(String detail) {
        return new PointsException(PointsErrorCode.POINTS_INVALID_ARGUMENT, detail);
    }
}
