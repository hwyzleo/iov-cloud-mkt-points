package net.hwyz.iov.cloud.mkt.points.service.infrastructure.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Clock;

/**
 * 积分域基础装配：UTC 时钟与配置绑定。
 * <p>
 * 过期判定、有效期计算与流水时间统一使用服务端 UTC 时钟（D-001/D-005），
 * 不读取 JVM 默认时区，也不使用数据库 NOW()。
 *
 * @author hwyz_leo
 */
@Configuration
@EnableScheduling
@EnableConfigurationProperties(PointsProperties.class)
public class PointsConfig {

    /**
     * 服务端时钟（UTC）。
     *
     * @return 时钟
     */
    @Bean
    public Clock pointsClock() {
        return Clock.systemUTC();
    }
}
