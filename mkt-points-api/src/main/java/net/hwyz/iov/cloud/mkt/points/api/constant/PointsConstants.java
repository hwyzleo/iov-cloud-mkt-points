package net.hwyz.iov.cloud.mkt.points.api.constant;

/**
 * 积分服务对外契约常量。
 * <p>
 * MKT-POINTS-DSN-CR-001 D-007：内部同步接口路径固定 {@code /api/service/points/v1}，
 * 积分变动事件主题与 schema 版本随 API 模块发布，下游服务直接引用，不复制字面量。
 *
 * @author hwyz_leo
 */
public final class PointsConstants {

    /**
     * 首版唯一点数类型
     */
    public static final String POINTS_TYPE = "POINTS";

    /**
     * 内部服务接口路径前缀
     */
    public static final String SERVICE_PATH = "/api/service/points/v1";

    /**
     * 服务名（Feign 名与 Nacos 注册名）
     */
    public static final String SERVICE_NAME = "mkt-points";

    /**
     * 积分变动事件主题
     */
    public static final String TOPIC_POINTS_CHANGED = "mkt.points.changed";

    /**
     * 积分变动事件 schema 版本
     */
    public static final String EVENT_SCHEMA_VERSION = "v1";

    private PointsConstants() {
    }
}
