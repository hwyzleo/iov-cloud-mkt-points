package net.hwyz.iov.cloud.mkt.points.service.domain.service;

import net.hwyz.iov.cloud.mkt.points.service.common.enums.SceneType;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsErrorCode;
import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsException;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsRule;

import java.time.Instant;
import java.util.List;

/**
 * 规则匹配（D-004）：按场景匹配唯一启用且有效的规则。
 * <p>
 * 未匹配到任何规则抛 RULE_NOT_FOUND；场景存在规则但全部停用/过期抛 RULE_DISABLED；
 * 不按缺省值放行（AC-021）。
 *
 * @author hwyz_leo
 */
public final class PointsRuleMatcher {

    private PointsRuleMatcher() {
    }

    /**
     * 匹配规则。
     *
     * @param rules      同场景候选规则（含停用/过期）
     * @param sceneType  场景类型
     * @param sceneValue 场景值
     * @param now        服务端当前时间
     * @return 唯一启用且有效的规则
     */
    public static PointsRule match(List<PointsRule> rules, SceneType sceneType, String sceneValue, Instant now) {
        boolean sceneExists = false;
        for (PointsRule rule : rules) {
            if (!rule.matchesScene(sceneType, sceneValue)) {
                continue;
            }
            sceneExists = true;
            if (rule.activeAt(now)) {
                return rule;
            }
        }
        if (sceneExists) {
            throw new PointsException(PointsErrorCode.POINTS_RULE_DISABLED,
                    "场景 " + sceneType + "/" + sceneValue + " 的规则未启用或不在有效期");
        }
        throw new PointsException(PointsErrorCode.POINTS_RULE_NOT_FOUND,
                "未配置场景 " + sceneType + "/" + sceneValue + " 的积分规则");
    }
}
