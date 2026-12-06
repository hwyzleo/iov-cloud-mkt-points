package net.hwyz.iov.cloud.mkt.points.service.adapter.web.vo.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * 管理端账户响应。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PointsAccountResponse {

    private String userId;

    private String pointsType;

    private Long balance;

    private Long totalEarned;

    private Long totalConsumed;

    private String status;

    private Integer lockVersion;

    private Instant updatedAt;
}
