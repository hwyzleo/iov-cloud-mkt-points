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
 * 消耗分摊表持久化对象。
 *
 * @author hwyz_leo
 */
@Data
@TableName(value = "points_consume_allocation", autoResultMap = true)
public class PointsConsumeAllocationPo implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("ledger_id")
    private String ledgerId;

    @TableField("entry_id")
    private String entryId;

    @TableField("amount")
    private Long amount;

    @TableField(value = "create_time", jdbcType = JdbcType.TIMESTAMP, typeHandler = UtcInstantTypeHandler.class)
    private Instant createTime;
}
