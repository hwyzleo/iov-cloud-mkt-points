package net.hwyz.iov.cloud.mkt.points.service.common.enums;

import java.util.Locale;

/**
 * 账户状态（D-001）：FROZEN 拒绝获取、消耗与调整，查询可用。
 *
 * @author hwyz_leo
 */
public enum AccountStatus {

    /**
     * 正常
     */
    ENABLED,

    /**
     * 冻结
     */
    FROZEN;

    /**
     * 解析状态，未知值返回 null。
     *
     * @param value 原始值
     * @return 状态
     */
    public static AccountStatus parse(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        for (AccountStatus status : values()) {
            if (status.name().equals(normalized)) {
                return status;
            }
        }
        return null;
    }
}
