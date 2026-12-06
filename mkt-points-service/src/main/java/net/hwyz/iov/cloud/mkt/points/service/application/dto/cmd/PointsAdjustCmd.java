package net.hwyz.iov.cloud.mkt.points.service.application.dto.cmd;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 人工调整命令（D-006）：action 仅允许 ADJUST_GRANT / ADJUST_DEDUCT。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PointsAdjustCmd {

    private String userId;

    private String pointsType;

    private String action;

    private Long amount;

    private String requestId;

    private String bizId;

    private String reason;

    private String operator;
}
