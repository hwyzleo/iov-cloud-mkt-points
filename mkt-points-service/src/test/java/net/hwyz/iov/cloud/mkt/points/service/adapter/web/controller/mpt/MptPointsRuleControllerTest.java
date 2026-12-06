package net.hwyz.iov.cloud.mkt.points.service.adapter.web.controller.mpt;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import net.hwyz.iov.cloud.framework.security.annotation.RequiresPermissions;
import net.hwyz.iov.cloud.framework.web.context.SecurityContextHolder;
import net.hwyz.iov.cloud.mkt.points.service.adapter.web.handler.PointsExceptionHandler;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsRuleResult;
import net.hwyz.iov.cloud.mkt.points.service.application.service.PointsRuleAppService;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsErrorCode;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 积分规则管理接口契约测试（D-004 / D-009 / AT-005）。
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("MPT 积分规则 - 路由/权限点/字段/错误语义")
class MptPointsRuleControllerTest {

    private static final String BASE = "/api/mpt/points/v1/rules";

    @Mock
    private PointsRuleAppService pointsRuleAppService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.setUserName("tester");
        MptPointsRuleController controller = new MptPointsRuleController(pointsRuleAppService);
        ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new PointsExceptionHandler())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
                .build();
    }

    @Test
    @DisplayName("新建规则返回规则编码与默认停用状态")
    void 新建规则契约() throws Exception {
        when(pointsRuleAppService.create(any())).thenReturn(ruleResult("DISABLED"));

        String body = "{\"ruleCode\":\"RULE_X\",\"ruleName\":\"规则\",\"sceneType\":\"EARN\","
                + "\"sceneValue\":\"COMMUNITY_POST\",\"pointsValue\":10,\"singleLimit\":10}";

        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("000000"))
                .andExpect(jsonPath("$.data.ruleCode").value("RULE_X"))
                .andExpect(jsonPath("$.data.status").value("DISABLED"));

        ArgumentCaptor<net.hwyz.iov.cloud.mkt.points.service.application.dto.cmd.PointsRuleCmd> captor =
                ArgumentCaptor.forClass(
                        net.hwyz.iov.cloud.mkt.points.service.application.dto.cmd.PointsRuleCmd.class);
        verify(pointsRuleAppService).create(captor.capture());
        assertEquals("COMMUNITY_POST", captor.getValue().getSceneValue());
    }

    @Test
    @DisplayName("字段校验失败返回 400 与参数错误码")
    void 字段校验失败() throws Exception {
        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ruleCode\":\"RULE_X\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("107000"));
    }

    @Test
    @DisplayName("场景启用冲突返回 409 与规则冲突错误码")
    void 规则冲突语义() throws Exception {
        when(pointsRuleAppService.create(any()))
                .thenThrow(new PointsException(PointsErrorCode.POINTS_RULE_CONFLICT));

        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ruleCode\":\"RULE_X\",\"ruleName\":\"规则\",\"sceneType\":\"EARN\","
                                + "\"sceneValue\":\"COMMUNITY_POST\",\"pointsValue\":10}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("107010"));
    }

    @Test
    @DisplayName("启停接口路径与权限点一致")
    void 启停权限点() throws Exception {
        when(pointsRuleAppService.changeStatus(any(), any(), any(), any()))
                .thenReturn(ruleResult("ENABLED"));

        mockMvc.perform(put(BASE + "/RULE_X/status").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ENABLED\",\"expectedLockVersion\":0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ENABLED"));
    }

    @Test
    @DisplayName("后端权限注解与菜单迁移权限码一致")
    void 权限注解一致() throws Exception {
        assertPermission("list", "mkt:points:rule:query");
        assertPermission("create", "mkt:points:rule:add");
        assertPermission("update", "mkt:points:rule:edit");
        assertPermission("changeStatus", "mkt:points:rule:edit");
    }

    private void assertPermission(String methodName, String expected) throws Exception {
        Method method = null;
        for (Method candidate : MptPointsRuleController.class.getDeclaredMethods()) {
            if (candidate.getName().equals(methodName)) {
                method = candidate;
                break;
            }
        }
        assertNotNull(method, "缺少方法: " + methodName);
        RequiresPermissions annotation = method.getAnnotation(RequiresPermissions.class);
        assertNotNull(annotation, "缺少权限注解: " + methodName);
        assertEquals(expected, annotation.value()[0]);
    }

    private PointsRuleResult ruleResult(String status) {
        return PointsRuleResult.builder()
                .ruleCode("RULE_X")
                .ruleName("规则")
                .sceneType("EARN")
                .sceneValue("COMMUNITY_POST")
                .pointsValue(10L)
                .singleLimit(10L)
                .status(status)
                .lockVersion(0)
                .build();
    }
}
