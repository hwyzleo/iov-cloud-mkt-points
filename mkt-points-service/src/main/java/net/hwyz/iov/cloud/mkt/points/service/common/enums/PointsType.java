package net.hwyz.iov.cloud.mkt.points.service.common.enums;

import java.util.Locale;

/**
 * 点数类型（首版仅 POINTS，预留多类型扩展但不启用）。
 *
 * @author hwyz_leo
 */
public enum PointsType {

    /**
     * 积分
     */
    POINTS;

    /**
     * 规范化并校验点数类型：缺省为 POINTS，未知类型拒绝。
     *
     * @param value 原始值
     * @return 点数类型
     */
    public static PointsType parse(String value) {
        if (value == null || value.isBlank()) {
            return POINTS;
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        for (PointsType type : values()) {
            if (type.name().equals(normalized)) {
                return type;
            }
        }
        return null;
    }
}
