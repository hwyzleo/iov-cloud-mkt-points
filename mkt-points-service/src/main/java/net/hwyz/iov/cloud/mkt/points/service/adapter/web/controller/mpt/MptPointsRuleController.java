package net.hwyz.iov.cloud.mkt.points.service.adapter.web.controller.mpt;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.framework.common.bean.ApiResponse;
import net.hwyz.iov.cloud.framework.common.bean.PageResult;
import net.hwyz.iov.cloud.framework.security.annotation.RequiresPermissions;
import net.hwyz.iov.cloud.framework.web.controller.BaseController;
import net.hwyz.iov.cloud.framework.web.util.PageUtil;
import net.hwyz.iov.cloud.mkt.points.service.adapter.web.assembler.PointsWebAssembler;
import net.hwyz.iov.cloud.mkt.points.service.adapter.web.support.OperatorResolver;
import net.hwyz.iov.cloud.mkt.points.service.adapter.web.vo.request.PointsRuleSaveRequest;
import net.hwyz.iov.cloud.mkt.points.service.adapter.web.vo.request.PointsRuleStatusRequest;
import net.hwyz.iov.cloud.mkt.points.service.adapter.web.vo.response.PointsRuleResponse;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsRuleResult;
import net.hwyz.iov.cloud.mkt.points.service.application.service.PointsRuleAppService;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.RuleStatus;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.SceneType;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsException;
import net.hwyz.iov.cloud.mkt.points.service.common.util.PointsGuard;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsRuleSearchCriteria;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 积分规则管理 API（D-004 / US-005 / US-009）。
 *
 * @author hwyz_leo
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/mpt/points/v1/rules")
public class MptPointsRuleController extends BaseController {

    private final PointsRuleAppService pointsRuleAppService;

    /**
     * 规则列表（物理分页）。
     *
     * @param sceneType  场景类型
     * @param sceneValue 场景值
     * @param status     状态
     * @param keyword    编码/名称关键词
     * @return 规则分页
     */
    @RequiresPermissions("mkt:points:rule:query")
    @GetMapping("/list")
    public ApiResponse<PageResult<PointsRuleResponse>> list(
            @RequestParam(value = "sceneType", required = false) String sceneType,
            @RequestParam(value = "sceneValue", required = false) String sceneValue,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "keyword", required = false) String keyword) {
        startPage();
        List<PointsRuleResult> results = pointsRuleAppService.search(PointsRuleSearchCriteria.builder()
                .sceneType(parseSceneType(sceneType))
                .sceneValue(PointsGuard.optionalText(sceneValue, "sceneValue"))
                .status(parseStatus(status))
                .keyword(PointsGuard.optionalText(keyword, "keyword"))
                .build());
        return ApiResponse.ok(getPageResult(PageUtil.convert(results,
                PointsWebAssembler::toRuleResponse)));
    }

    /**
     * 新建规则。
     *
     * @param request 规则请求
     * @return 规则
     */
    @RequiresPermissions("mkt:points:rule:add")
    @PostMapping
    public ApiResponse<PointsRuleResponse> create(@RequestBody @Valid PointsRuleSaveRequest request) {
        return ApiResponse.ok(PointsWebAssembler.toRuleResponse(
                pointsRuleAppService.create(PointsWebAssembler.toCreateCmd(request,
                        OperatorResolver.currentOperator()))));
    }

    /**
     * 更新规则。
     *
     * @param ruleCode 规则编码
     * @param request  规则请求
     * @return 规则
     */
    @RequiresPermissions("mkt:points:rule:edit")
    @PutMapping("/{ruleCode}")
    public ApiResponse<PointsRuleResponse> update(@PathVariable("ruleCode") String ruleCode,
                                                  @RequestBody @Valid PointsRuleSaveRequest request) {
        return ApiResponse.ok(PointsWebAssembler.toRuleResponse(
                pointsRuleAppService.update(PointsWebAssembler.toUpdateCmd(ruleCode, request,
                        OperatorResolver.currentOperator()))));
    }

    /**
     * 启停规则。
     *
     * @param ruleCode 规则编码
     * @param request  状态请求
     * @return 规则
     */
    @RequiresPermissions("mkt:points:rule:edit")
    @PutMapping("/{ruleCode}/status")
    public ApiResponse<PointsRuleResponse> changeStatus(@PathVariable("ruleCode") String ruleCode,
                                                        @RequestBody @Valid PointsRuleStatusRequest request) {
        return ApiResponse.ok(PointsWebAssembler.toRuleResponse(
                pointsRuleAppService.changeStatus(ruleCode, request.getStatus(),
                        request.getExpectedLockVersion(), OperatorResolver.currentOperator())));
    }

    private SceneType parseSceneType(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        SceneType sceneType = SceneType.parse(value);
        if (sceneType == null) {
            throw PointsException.invalidArgument("sceneType 仅允许 EARN / CONSUME");
        }
        return sceneType;
    }

    private RuleStatus parseStatus(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        RuleStatus status = RuleStatus.parse(value);
        if (status == null) {
            throw PointsException.invalidArgument("status 仅允许 ENABLED / DISABLED");
        }
        return status;
    }
}
