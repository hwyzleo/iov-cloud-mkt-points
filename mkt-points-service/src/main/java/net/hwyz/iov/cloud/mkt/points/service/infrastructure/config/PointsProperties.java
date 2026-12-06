package net.hwyz.iov.cloud.mkt.points.service.infrastructure.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 积分服务配置（非敏感逻辑开关与固定语义）。
 *
 * @author hwyz_leo
 */
@Data
@ConfigurationProperties(prefix = "points")
public class PointsProperties {

    /**
     * 入账默认有效期（天），规则未配置时使用
     */
    private int defaultValidDays = 365;

    /**
     * 内部流水查询默认页大小
     */
    private int pageSizeDefault = 10;

    /**
     * 内部流水查询最大页大小
     */
    private int pageSizeMax = 50;

    /**
     * 到期清算
     */
    private Expire expire = new Expire();

    /**
     * 积分变动事件
     */
    private Event event = new Event();

    /**
     * 发件箱
     */
    private Outbox outbox = new Outbox();

    /**
     * 到期清算配置。
     */
    @Data
    public static class Expire {

        /**
         * 是否启用调度
         */
        private boolean schedulerEnabled = true;

        /**
         * 调度周期（毫秒）
         */
        private long intervalMs = 30000L;

        /**
         * 单批上限
         */
        private int batchSize = 200;
    }

    /**
     * 事件配置。
     */
    @Data
    public static class Event {

        /**
         * 事件主题
         */
        private String topic = "mkt.points.changed";

        /**
         * 事件 schema 版本
         */
        private String schemaVersion = "v1";
    }

    /**
     * 发件箱配置。
     */
    @Data
    public static class Outbox {

        /**
         * 中继
         */
        private Relay relay = new Relay();
    }

    /**
     * 中继配置。
     */
    @Data
    public static class Relay {

        /**
         * 是否启用中继
         */
        private boolean enabled = true;

        /**
         * 扫描周期（毫秒）
         */
        private long scanIntervalMs = 10000L;

        /**
         * 单批上限
         */
        private int batchSize = 100;

        /**
         * 最大重试次数
         */
        private int maxRetry = 10;

        /**
         * 基础退避（毫秒）
         */
        private long baseBackoffMs = 5000L;

        /**
         * 最大退避（毫秒）
         */
        private long maxBackoffMs = 300000L;

        /**
         * 发送等待超时（秒）
         */
        private long sendTimeoutSeconds = 30L;
    }
}
