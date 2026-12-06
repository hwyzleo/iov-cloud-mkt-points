package net.hwyz.iov.cloud.mkt.points.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * 积分账户查询结果。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PointsAccountResult {

    private String userId;

    private String pointsType;

    private Long balance;

    private Long totalEarned;

    private Long totalConsumed;

    private String status;

    private Integer lockVersion;

    private Instant updatedAt;
}
