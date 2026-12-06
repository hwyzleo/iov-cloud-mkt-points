package net.hwyz.iov.cloud.mkt.points.service.application.dto.cmd;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 积分消耗命令（D-003）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PointsConsumeCmd {

    private String userId;

    private String pointsType;

    private String consumeType;

    private Long amount;

    private String requestId;

    private String bizId;
}
