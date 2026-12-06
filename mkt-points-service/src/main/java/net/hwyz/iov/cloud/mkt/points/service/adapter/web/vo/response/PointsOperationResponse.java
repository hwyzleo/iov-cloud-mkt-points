package net.hwyz.iov.cloud.mkt.points.service.adapter.web.vo.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * 管理端运营操作记录响应。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PointsOperationResponse {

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
