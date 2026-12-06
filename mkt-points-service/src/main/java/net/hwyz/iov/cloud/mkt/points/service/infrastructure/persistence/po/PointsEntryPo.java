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
 * 积分入账明细表持久化对象。
 *
 * @author hwyz_leo
 */
@Data
@TableName(value = "points_entry", autoResultMap = true)
public class PointsEntryPo implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("entry_id")
    private String entryId;

    @TableField("user_id")
    private String userId;

    @TableField("points_type")
    private String pointsType;

    @TableField("source_type")
    private String sourceType;

    @TableField("amount")
    private Long amount;

    @TableField("remaining_amount")
    private Long remainingAmount;

    @TableField(value = "expire_at", jdbcType = JdbcType.TIMESTAMP, typeHandler = UtcInstantTypeHandler.class)
    private Instant expireAt;

    @TableField("request_id")
    private String requestId;

    @TableField("biz_id")
    private String bizId;

    @TableField("status")
    private String status;

    @TableField("create_by")
    private String createBy;

    @TableField(value = "create_time", jdbcType = JdbcType.TIMESTAMP, typeHandler = UtcInstantTypeHandler.class)
    private Instant createTime;

    @TableField("modify_by")
    private String modifyBy;

    @TableField(value = "modify_time", jdbcType = JdbcType.TIMESTAMP, typeHandler = UtcInstantTypeHandler.class)
    private Instant modifyTime;
}
