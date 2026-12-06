package net.hwyz.iov.cloud.mkt.points.service.adapter.web.handler;

import net.hwyz.iov.cloud.framework.common.bean.ApiResponse;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsErrorCode;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * 积分异常处理器测试（D-008 / AT-008）。
 *
 * @author hwyz_leo
 */
@DisplayName("积分异常映射 - HTTP 状态与错误码")
class PointsExceptionHandlerTest {

    private final PointsExceptionHandler handler = new PointsExceptionHandler();

    @Test
    @DisplayName("参数非法映射 400")
    void 参数非法() {
        assertStatus(PointsErrorCode.POINTS_INVALID_ARGUMENT, HttpStatus.BAD_REQUEST);
    }

    @Test
    @DisplayName("账户不存在映射 404")
    void 账户不存在() {
        assertStatus(PointsErrorCode.POINTS_ACCOUNT_NOT_FOUND, HttpStatus.NOT_FOUND);
    }

    @Test
    @DisplayName("规则不存在映射 404")
    void 规则不存在() {
        assertStatus(PointsErrorCode.POINTS_RULE_NOT_FOUND, HttpStatus.NOT_FOUND);
    }

    @Test
    @DisplayName("余额不足映射 409")
    void 余额不足() {
        assertStatus(PointsErrorCode.POINTS_INSUFFICIENT_BALANCE, HttpStatus.CONFLICT);
    }

    @Test
    @DisplayName("幂等冲突映射 409")
    void 幂等冲突() {
        assertStatus(PointsErrorCode.POINTS_IDEMPOTENCY_CONFLICT, HttpStatus.CONFLICT);
    }

    @Test
    @DisplayName("未登录映射 401")
    void 未登录() {
        assertStatus(PointsErrorCode.POINTS_UNAUTHENTICATED, HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("无权限映射 403")
    void 无权限() {
        assertStatus(PointsErrorCode.POINTS_NO_PERMISSION, HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("暂不可用映射 503")
    void 暂不可用() {
        assertStatus(PointsErrorCode.POINTS_TEMPORARILY_UNAVAILABLE, HttpStatus.SERVICE_UNAVAILABLE);
    }

    @Test
    @DisplayName("错误响应禁止缓存并携带错误码")
    void 错误响应不可缓存() {
        MockHttpServletResponse response = new MockHttpServletResponse();
        ResponseEntity<ApiResponse<Void>> entity = handler.handlePointsException(
                new PointsException(PointsErrorCode.POINTS_INSUFFICIENT_BALANCE), response);

        assertEquals("no-store", response.getHeader("Cache-Control"));
        assertNotNull(entity.getBody());
        assertEquals(PointsErrorCode.POINTS_INSUFFICIENT_BALANCE.getCode(), entity.getBody().getCode());
    }

    private void assertStatus(PointsErrorCode errorCode, HttpStatus expected) {
        ResponseEntity<ApiResponse<Void>> entity = handler.handlePointsException(
                new PointsException(errorCode), new MockHttpServletResponse());
        assertEquals(expected, entity.getStatusCode());
        assertEquals(errorCode.getCode(), entity.getBody().getCode());
    }
}
