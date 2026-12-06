package net.hwyz.iov.cloud.mkt.points.service.infrastructure.persistence.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import net.hwyz.iov.cloud.framework.mysql.typehandler.UtcInstantTypeHandler;
import org.apache.ibatis.type.JdbcType;

import java.io.Serializable;
import java.time.Instant;

/**
 * 积分流水表持久化对象（不可变）。
 *
 * @author hwyz_leo
 */
@Data
@TableName(value = "points_ledger", autoResultMap = true)
public class PointsLedgerPo implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("ledger_id")
    private String ledgerId;

    @TableField("user_id")
    private String userId;

    @TableField("points_type")
    private String pointsType;

    @TableField("direction")
    private String direction;

    @TableField("amount")
    private Long amount;

    @TableField("balance_after")
    private Long balanceAfter;

    @TableField("source_type")
    private String sourceType;

    @TableField("consume_type")
    private String consumeType;

    @TableField("biz_id")
    private String bizId;

    @TableField("request_id")
    private String requestId;

    @TableField("ref_ledger_id")
    private String refLedgerId;

    @TableField("operator")
    private String operator;

    @TableField(value = "occurred_at", jdbcType = JdbcType.TIMESTAMP, typeHandler = UtcInstantTypeHandler.class)
    private Instant occurredAt;

    @TableField("remark")
    private String remark;

    @TableField("command_hash")
    private String commandHash;
}
