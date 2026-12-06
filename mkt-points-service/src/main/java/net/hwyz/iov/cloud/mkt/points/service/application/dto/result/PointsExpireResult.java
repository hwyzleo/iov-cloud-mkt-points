package net.hwyz.iov.cloud.mkt.points.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * 到期清算执行结果。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PointsExpireResult {

    private int scannedEntries;

    private int expiredEntries;

    private long expiredAmount;

    private Instant executedAt;
}
