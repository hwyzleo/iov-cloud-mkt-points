package net.hwyz.iov.cloud.mkt.points.service.common.enums;

import java.util.Locale;

/**
 * 规则状态（D-004）。
 *
 * @author hwyz_leo
 */
public enum RuleStatus {

    /**
     * 启用
     */
    ENABLED,

    /**
     * 停用
     */
    DISABLED;

    /**
     * 解析状态，未知值返回 null。
     *
     * @param value 原始值
     * @return 状态
     */
    public static RuleStatus parse(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        for (RuleStatus status : values()) {
            if (status.name().equals(normalized)) {
                return status;
            }
        }
        return null;
    }
}
