package net.hwyz.iov.cloud.mkt.points.service.application.dto.cmd;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 账户状态变更命令。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PointsAccountStatusCmd {

    private String userId;

    private String pointsType;

    private String status;

    private Integer expectedLockVersion;

    private String operator;
}
