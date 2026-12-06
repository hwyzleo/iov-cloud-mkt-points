package net.hwyz.iov.cloud.mkt.points.service.common.enums;

import java.util.Locale;

/**
 * 入账明细状态。
 *
 * @author hwyz_leo
 */
public enum EntryStatus {

    /**
     * 有可扣余额
     */
    ACTIVE,

    /**
     * 已扣完
     */
    EXHAUSTED,

    /**
     * 已到期清零
     */
    EXPIRED;

    /**
     * 解析状态，未知值返回 null。
     *
     * @param value 原始值
     * @return 状态
     */
    public static EntryStatus parse(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        for (EntryStatus status : values()) {
            if (status.name().equals(normalized)) {
                return status;
            }
        }
        return null;
    }
}
