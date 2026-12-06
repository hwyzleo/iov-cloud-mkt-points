package net.hwyz.iov.cloud.mkt.points.service.domain.model;

import lombok.Builder;
import lombok.Getter;
import lombok.ToString;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.AccountStatus;
import net.hwyz.iov.cloud.mkt.points.service.common.enums.PointsType;

/**
 * 账户检索条件（物理分页由 PageHelper 在数据库阶段介入）。
 *
 * @author hwyz_leo
 */
@Getter
@Builder
@ToString
public class PointsAccountSearchCriteria {

    private final String userId;

    private final PointsType pointsType;

    private final AccountStatus status;
}
