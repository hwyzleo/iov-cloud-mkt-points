package net.hwyz.iov.cloud.mkt.points.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

/**
 * 运营操作留痕（D-006）。
 *
 * @author hwyz_leo
 */
@Getter
@Builder
@AllArgsConstructor
public class PointsOperation {

    private final Long id;

    private final String operationId;

    private final String action;

    private final String objectType;

    private final String objectId;

    private final String operator;

    private final Instant operatedAt;

    private final String result;

    private final String requestId;

    private final String traceId;

    private final String remark;
}
