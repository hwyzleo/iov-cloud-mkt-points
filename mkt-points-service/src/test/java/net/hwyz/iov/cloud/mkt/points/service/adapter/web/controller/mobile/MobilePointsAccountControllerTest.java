package net.hwyz.iov.cloud.mkt.points.service.adapter.web.controller.mobile;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import net.hwyz.iov.cloud.framework.web.context.SecurityContextHolder;
import net.hwyz.iov.cloud.mkt.points.service.adapter.web.handler.PointsExceptionHandler;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsAccountResult;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsLedgerResult;
import net.hwyz.iov.cloud.mkt.points.service.application.service.PointsAccountQueryAppService;
import net.hwyz.iov.cloud.mkt.points.service.application.service.PointsLedgerQueryAppService;
import net.hwyz.iov.cloud.mkt.points.service.infrastructure.config.PointsProperties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.lang.reflect.Method;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 积分手机端接口契约测试（App 用户本人积分查询）。
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("手机端积分 - 本人身份取值/分页/未登录")
class MobilePointsAccountControllerTest {

    private static final String BASE = "/api/mobile/points/v1";

    /**
     * EDD-MPT 后台登录注解的全限定名（手机端接口禁止使用，按名称断言以免引入对注解类型的强依赖）。
     */
    private static final String MPT_LOGIN_ANNOTATION =
            "net.hwyz.iov.cloud.framework.security.annotation.RequiresLogin";

    @Mock
    private PointsAccountQueryAppService pointsAccountQueryAppService;
    @Mock
    private PointsLedgerQueryAppService pointsLedgerQueryAppService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        MobilePointsAccountController controller = new MobilePointsAccountController(
                pointsAccountQueryAppService, pointsLedgerQueryAppService, new PointsProperties());
        ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new PointsExceptionHandler())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
                .build();
        SecurityContextHolder.setUserId("10086");
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.getLocalMap().clear();
    }

    @Test
    @DisplayName("我的积分只按登录用户查询，不接收客户端自报 userId")
    void 我的积分按登录身份查询() throws Exception {
        when(pointsAccountQueryAppService.balance("10086", "POINTS")).thenReturn(account());

        mockMvc.perform(get(BASE + "/accounts/my"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("000000"))
                .andExpect(jsonPath("$.data.userId").value("10086"))
                .andExpect(jsonPath("$.data.pointsType").value("POINTS"))
                .andExpect(jsonPath("$.data.balance").value(120))
                .andExpect(jsonPath("$.data.totalEarned").value(200))
                .andExpect(jsonPath("$.data.totalConsumed").value(80))
                .andExpect(jsonPath("$.data.status").value("ENABLED"));

        verify(pointsAccountQueryAppService).balance("10086", "POINTS");
    }

    @Test
    @DisplayName("我的流水按 0 基页码查询并返回分页元数据")
    void 我的流水分页() throws Exception {
        when(pointsLedgerQueryAppService.search(any())).thenReturn(java.util.List.of(ledger()));

        mockMvc.perform(get(BASE + "/accounts/my/ledgers")
                        .param("direction", "EARN")
                        .param("page", "1")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("000000"))
                .andExpect(jsonPath("$.data.items[0].ledgerId").value("PL1"))
                .andExpect(jsonPath("$.data.items[0].direction").value("EARN"))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.page").value(1))
                .andExpect(jsonPath("$.data.size").value(20));
    }

    @Test
    @DisplayName("未登录返回 401 与未认证错误码")
    void 未登录拒绝() throws Exception {
        SecurityContextHolder.getLocalMap().clear();

        mockMvc.perform(get(BASE + "/accounts/my"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("107011"));
        mockMvc.perform(get(BASE + "/accounts/my/ledgers"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("107011"));
    }

    @Test
    @DisplayName("手机端接口不标注 EDD-MPT 登录注解（身份来自 SGW 注入的 X-User-Id）")
    void 不使用MPT登录注解() {
        assertNotAnnotatedWithMptLogin("myAccount");
        assertNotAnnotatedWithMptLogin("myLedgers");
    }

    private void assertNotAnnotatedWithMptLogin(String methodName) {
        Method method = null;
        for (Method candidate : MobilePointsAccountController.class.getDeclaredMethods()) {
            if (candidate.getName().equals(methodName)) {
                method = candidate;
                break;
            }
        }
        assertNotNull(method, "缺少方法: " + methodName);
        boolean annotated = Arrays.stream(method.getAnnotations())
                .anyMatch(annotation -> MPT_LOGIN_ANNOTATION.equals(annotation.annotationType().getName()));
        assertFalse(annotated, "手机端接口不应标注 MPT 登录注解，否则 App 请求必被拦成异常: " + methodName);
    }

    private PointsAccountResult account() {
        return PointsAccountResult.builder()
                .userId("10086")
                .pointsType("POINTS")
                .balance(120L)
                .totalEarned(200L)
                .totalConsumed(80L)
                .status("ENABLED")
                .lockVersion(3)
                .build();
    }

    private PointsLedgerResult ledger() {
        return PointsLedgerResult.builder()
                .ledgerId("PL1")
                .userId("10086")
                .pointsType("POINTS")
                .direction("EARN")
                .amount(10L)
                .balanceAfter(120L)
                .sourceType("COMMUNITY_POST")
                .build();
    }
}
