package net.hwyz.iov.cloud.mkt.points.service.common.util;

import net.hwyz.iov.cloud.mkt.points.service.common.exception.PointsException;

/**
 * 积分参数守卫：统一空值/数值边界校验，错误信息不包含敏感数据。
 *
 * @author hwyz_leo
 */
public final class PointsGuard {

    private static final int MAX_TEXT_LENGTH = 64;

    private PointsGuard() {
    }

    /**
     * 必填文本（去空白后 1..64）
     *
     * @param value 原始值
     * @param field 字段名
     * @return 去空白后的值
     */
    public static String requireText(String value, String field) {
        if (value == null || value.trim().isEmpty()) {
            throw PointsException.invalidArgument(field + " 不能为空");
        }
        String trimmed = value.trim();
        if (trimmed.length() > MAX_TEXT_LENGTH) {
            throw PointsException.invalidArgument(field + " 长度不能超过 " + MAX_TEXT_LENGTH);
        }
        return trimmed;
    }

    /**
     * 可选文本（去空白，超长拒绝）
     *
     * @param value 原始值
     * @param field 字段名
     * @return 去空白后的值或 null
     */
    public static String optionalText(String value, String field) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() > 255) {
            throw PointsException.invalidArgument(field + " 长度不能超过 255");
        }
        return trimmed;
    }

    /**
     * 必填正数（> 0）
     *
     * @param value 原始值
     * @param field 字段名
     * @return 数值
     */
    public static long requirePositive(Long value, String field) {
        if (value == null) {
            throw PointsException.invalidArgument(field + " 不能为空");
        }
        if (value <= 0) {
            throw PointsException.invalidArgument(field + " 必须大于 0");
        }
        return value;
    }

    /**
     * 可选非负数（>= 0）
     *
     * @param value 原始值
     * @param field 字段名
     * @return 数值或 null
     */
    public static Long optionalNonNegative(Long value, String field) {
        if (value == null) {
            return null;
        }
        if (value < 0) {
            throw PointsException.invalidArgument(field + " 不能为负数");
        }
        return value;
    }

    /**
     * 页码（>= 1）
     *
     * @param value        原始值
     * @param defaultValue 缺省值
     * @return 页码
     */
    public static int pageNum(Integer value, int defaultValue) {
        if (value == null || value < 1) {
            return defaultValue;
        }
        return value;
    }

    /**
     * 页大小（1..max）
     *
     * @param value        原始值
     * @param defaultValue 缺省值
     * @param max          上限
     * @return 页大小
     */
    public static int pageSize(Integer value, int defaultValue, int max) {
        if (value == null || value < 1) {
            return defaultValue;
        }
        return Math.min(value, max);
    }

    /**
     * 安全相加，溢出按参数非法处理
     *
     * @param left  左值
     * @param right 右值
     * @return 合计
     */
    public static long addExact(long left, long right) {
        try {
            return Math.addExact(left, right);
        } catch (ArithmeticException e) {
            throw PointsException.invalidArgument("积分数值超出可表示范围");
        }
    }

    /**
     * 安全相减，结果不得为负
     *
     * @param left  左值
     * @param right 右值
     * @param field 字段名
     * @return 差值
     */
    public static long subtractNonNegative(long left, long right, String field) {
        if (right > left) {
            throw PointsException.invalidArgument(field + " 不能超过可用值");
        }
        return left - right;
    }
}
