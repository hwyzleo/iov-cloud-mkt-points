package net.hwyz.iov.cloud.mkt.points.service.domain.model;

import lombok.Builder;
import lombok.Getter;
import lombok.ToString;

import java.time.Instant;
import java.util.List;

/**
 * 运营操作检索条件。
 *
 * @author hwyz_leo
 */
@Getter
@Builder
@ToString
public class PointsOperationSearchCriteria {

    private final List<String> actions;

    private final String operator;

    private final Instant beginTime;

    private final Instant endTime;
}
