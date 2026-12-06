package net.hwyz.iov.cloud.mkt.points.service.common.enums;

/**
 * 运营动作与对象类型常量（D-006 审计留痕）。
 *
 * @author hwyz_leo
 */
public final class PointsOperationActions {

    public static final String ADJUST_GRANT = "ADJUST_GRANT";
    public static final String ADJUST_DEDUCT = "ADJUST_DEDUCT";
    public static final String FREEZE = "FREEZE";
    public static final String UNFREEZE = "UNFREEZE";
    public static final String RULE_CREATE = "RULE_CREATE";
    public static final String RULE_UPDATE = "RULE_UPDATE";
    public static final String RULE_STATUS = "RULE_STATUS";
    public static final String EXPIRE_RUN = "EXPIRE_RUN";

    public static final String OBJECT_ACCOUNT = "ACCOUNT";
    public static final String OBJECT_RULE = "RULE";

    public static final String RESULT_SUCCESS = "SUCCESS";
    public static final String RESULT_FAILED = "FAILED";

    private PointsOperationActions() {
    }
}
