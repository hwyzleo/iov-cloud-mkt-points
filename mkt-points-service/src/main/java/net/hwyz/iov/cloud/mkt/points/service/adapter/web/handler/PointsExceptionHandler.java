package net.hwyz.iov.cloud.mkt.points.service.adapter.web.handler;

import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.framework.common.bean.ApiResponse;
import net.hwyz.iov.cloud.framework.common.exception.ErrorCode;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsErrorCode;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * 积分域异常处理器（D-008）。
 * <p>
 * 参数错误 400、未登录 401、无权限 403、账户/规则不存在 404、幂等/状态/上限冲突 409、
 * 数据源异常 503；响应体仍是平台统一错误包装（含 traceId），不返回伪成功。
 *
 * @author hwyz_leo
 */
@Slf4j
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class PointsExceptionHandler {

    /**
     * 积分域业务异常。
     *
     * @param exception 业务异常
     * @param response  HTTP 响应（no-store，避免错误被缓存）
     * @return 统一错误包装
     */
    @ExceptionHandler(PointsException.class)
    public ResponseEntity<ApiResponse<Void>> handlePointsException(PointsException exception,
                                                                  HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        ErrorCode errorCode = exception.getErrorCode();
        log.warn("积分域业务异常: code={}, message={}", errorCode.getCode(), exception.getMessage());
        return ResponseEntity.status(statusOf(errorCode))
                .body(ApiResponse.fail(errorCode, exception.getMessage()));
    }

    /**
     * 请求体字段校验失败。
     *
     * @param exception 校验异常
     * @return 400 + 参数校验错误码
     */
    @ExceptionHandler({MethodArgumentNotValidException.class, BindException.class})
    public ResponseEntity<ApiResponse<Void>> handleValidation(BindException exception) {
        String detail = exception.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .orElse("请求参数校验失败");
        return badRequest(detail);
    }

    /**
     * 缺少必填请求参数。
     *
     * @param exception 缺参异常
     * @return 400 + 参数校验错误码
     */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiResponse<Void>> handleMissingParameter(
            MissingServletRequestParameterException exception) {
        return badRequest("缺少必填参数: " + exception.getParameterName());
    }

    /**
     * 参数类型不匹配。
     *
     * @param exception 类型异常
     * @return 400 + 参数校验错误码
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Void>> handleTypeMismatch(MethodArgumentTypeMismatchException exception) {
        return badRequest("参数类型不合法: " + exception.getName());
    }

    /**
     * 请求体不可解析。
     *
     * @param exception 解析异常
     * @return 400 + 参数校验错误码
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> handleUnreadable(HttpMessageNotReadableException exception) {
        log.warn("积分请求体解析失败: {}", exception.getMessage());
        return badRequest("请求体格式不合法");
    }

    /**
     * 数据源异常：不返回部分结果。
     *
     * @param exception 数据访问异常
     * @return 503 + 暂不可用错误码
     */
    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<ApiResponse<Void>> handleDataAccess(DataAccessException exception) {
        log.error("积分数据源异常: {}", exception.getMessage());
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(ApiResponse.fail(PointsErrorCode.POINTS_TEMPORARILY_UNAVAILABLE));
    }

    private ResponseEntity<ApiResponse<Void>> badRequest(String detail) {
        log.warn("积分请求参数错误: {}", detail);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.fail(PointsErrorCode.POINTS_INVALID_ARGUMENT, detail));
    }

    private HttpStatus statusOf(ErrorCode errorCode) {
        String code = errorCode.getCode();
        if (PointsErrorCode.POINTS_UNAUTHENTICATED.getCode().equals(code)) {
            return HttpStatus.UNAUTHORIZED;
        }
        if (PointsErrorCode.POINTS_NO_PERMISSION.getCode().equals(code)) {
            return HttpStatus.FORBIDDEN;
        }
        if (PointsErrorCode.POINTS_ACCOUNT_NOT_FOUND.getCode().equals(code)
                || PointsErrorCode.POINTS_RULE_NOT_FOUND.getCode().equals(code)) {
            return HttpStatus.NOT_FOUND;
        }
        if (PointsErrorCode.POINTS_TEMPORARILY_UNAVAILABLE.getCode().equals(code)) {
            return HttpStatus.SERVICE_UNAVAILABLE;
        }
        if (PointsErrorCode.POINTS_INVALID_ARGUMENT.getCode().equals(code)) {
            return HttpStatus.BAD_REQUEST;
        }
        return HttpStatus.CONFLICT;
    }
}
