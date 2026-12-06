package net.hwyz.iov.cloud.mkt.points.service.adapter.web.vo.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * 管理端到期清算响应。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PointsExpireResponse {

    private int scannedEntries;

    private int expiredEntries;

    private long expiredAmount;

    private Instant executedAt;
}
