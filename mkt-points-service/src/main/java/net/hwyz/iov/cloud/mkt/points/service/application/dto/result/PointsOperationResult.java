package net.hwyz.iov.cloud.mkt.points.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * 运营操作记录查询结果。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PointsOperationResult {

    private String operationId;

    private String action;

    private String objectType;

    private String objectId;

    private String operator;

    private Instant operatedAt;

    private String result;

    private String requestId;

    private String traceId;

    private String remark;
}
