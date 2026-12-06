package net.hwyz.iov.cloud.mkt.points.service.application.dto.cmd;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 消耗撤销命令（D-003）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PointsRefundCmd {

    private String ledgerId;

    private String userId;

    private String pointsType;

    private String requestId;

    private String bizId;

    private String reason;
}
