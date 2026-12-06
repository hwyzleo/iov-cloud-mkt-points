package net.hwyz.iov.cloud.mkt.points.service.infrastructure.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.points.service.application.service.PointsExpireAppService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 积分到期清算调度（D-005）。
 * <p>
 * 周期与单批上限可配置（{@code points.expire.*}）；可通过
 * {@code points.expire.scheduler-enabled=false} 在无需调度的环境关闭。
 *
 * @author hwyz_leo
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "points.expire", name = "scheduler-enabled", havingValue = "true",
        matchIfMissing = true)
public class PointsExpireScheduler {

    private final PointsExpireAppService pointsExpireAppService;

    /**
     * 定时执行一批到期清算。
     */
    @Scheduled(fixedDelayString = "${points.expire.interval-ms:30000}")
    public void expire() {
        try {
            pointsExpireAppService.scheduledExpire();
        } catch (Exception e) {
            log.error("积分到期清算调度执行失败: {}", e.getMessage(), e);
        }
    }
}
