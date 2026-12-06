package net.hwyz.iov.cloud.mkt.points.service.common.enums;

import java.util.Locale;

/**
 * 规则场景类型（D-004）。
 *
 * @author hwyz_leo
 */
public enum SceneType {

    /**
     * 获取
     */
    EARN,

    /**
     * 消耗
     */
    CONSUME;

    /**
     * 解析场景类型，未知值返回 null。
     *
     * @param value 原始值
     * @return 场景类型
     */
    public static SceneType parse(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        for (SceneType type : values()) {
            if (type.name().equals(normalized)) {
                return type;
            }
        }
        return null;
    }
}
