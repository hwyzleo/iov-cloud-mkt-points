package net.hwyz.iov.cloud.mkt.points.service.common.enums;

import java.util.Locale;

/**
 * 流水方向（需求 §4.1）。
 *
 * @author hwyz_leo
 */
public enum LedgerDirection {

    /**
     * 获取
     */
    EARN,

    /**
     * 消耗
     */
    CONSUME,

    /**
     * 到期清零
     */
    EXPIRE,

    /**
     * 人工发放
     */
    ADJUST_GRANT,

    /**
     * 人工扣减
     */
    ADJUST_DEDUCT,

    /**
     * 消耗撤销
     */
    CONSUME_REFUND;

    /**
     * 解析方向，未知值返回 null。
     *
     * @param value 原始值
     * @return 方向
     */
    public static LedgerDirection parse(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        for (LedgerDirection direction : values()) {
            if (direction.name().equals(normalized)) {
                return direction;
            }
        }
        return null;
    }
}
