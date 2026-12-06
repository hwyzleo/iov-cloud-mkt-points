package net.hwyz.iov.cloud.mkt.points.service.application.dto.cmd;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 积分获取命令（D-002）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PointsEarnCmd {

    private String userId;

    private String pointsType;

    private String sourceType;

    private Long amount;

    private String requestId;

    private String bizId;
}
