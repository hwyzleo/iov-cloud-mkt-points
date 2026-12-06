package net.hwyz.iov.cloud.mkt.points.service.common.util;

import cn.hutool.core.util.IdUtil;

/**
 * 积分域业务标识生成器（服务端权威标识）。
 *
 * @author hwyz_leo
 */
public final class PointsIdGenerator {

    private static final int RANDOM_LENGTH = 20;

    private PointsIdGenerator() {
    }

    /**
     * 流水号
     *
     * @return 流水号
     */
    public static String ledgerId() {
        return "PL" + IdUtil.nanoId(RANDOM_LENGTH);
    }

    /**
     * 入账明细标识
     *
     * @return 明细标识
     */
    public static String entryId() {
        return "PE" + IdUtil.nanoId(RANDOM_LENGTH);
    }

    /**
     * 运营操作标识
     *
     * @return 操作标识
     */
    public static String operationId() {
        return "PO" + IdUtil.nanoId(RANDOM_LENGTH);
    }

    /**
     * 事件标识
     *
     * @return 事件标识
     */
    public static String eventId() {
        return "EV" + IdUtil.nanoId(RANDOM_LENGTH);
    }

    /**
     * 到期清算的幂等键（按入账明细唯一）
     *
     * @param entryId 入账明细标识
     * @return 幂等键
     */
    public static String expireRequestId(String entryId) {
        return "EXPIRE:" + entryId;
    }
}
