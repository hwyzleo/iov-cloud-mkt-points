package net.hwyz.iov.cloud.mkt.points.service.domain.model;

import lombok.Builder;
import lombok.Getter;
import lombok.ToString;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.RuleStatus;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.SceneType;

/**
 * 规则检索条件。
 *
 * @author hwyz_leo
 */
@Getter
@Builder
@ToString
public class PointsRuleSearchCriteria {

    private final SceneType sceneType;

    private final String sceneValue;

    private final RuleStatus status;

    private final String keyword;
}
