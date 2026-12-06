package net.hwyz.iov.cloud.mkt.points.service.common.enums;

import java.util.Locale;

/**
 * Outbox 发布状态（与 OTD 域发件箱同构）。
 *
 * @author hwyz_leo
 */
public enum OutboxState {

    /**
     * 待发布
     */
    PENDING,

    /**
     * 失败可重试
     */
    FAILED_RETRYABLE,

    /**
     * 已发布
     */
    PUBLISHED,

    /**
     * 超过重试上限，需人工处置
     */
    DEAD;

    /**
     * 解析状态，未知值返回 null。
     *
     * @param value 原始值
     * @return 状态
     */
    public static OutboxState parse(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        for (OutboxState state : values()) {
            if (state.name().equals(normalized)) {
                return state;
            }
        }
        return null;
    }
}
