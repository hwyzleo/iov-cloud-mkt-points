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
 * 积分规则表持久化对象。
 *
 * @author hwyz_leo
 */
@Data
@TableName(value = "points_rule", autoResultMap = true)
public class PointsRulePo implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("rule_code")
    private String ruleCode;

    @TableField("rule_name")
    private String ruleName;

    @TableField("scene_type")
    private String sceneType;

    @TableField("scene_value")
    private String sceneValue;

    @TableField("points_value")
    private Long pointsValue;

    @TableField("single_limit")
    private Long singleLimit;

    @TableField("daily_limit")
    private Long dailyLimit;

    @TableField("weekly_limit")
    private Long weeklyLimit;

    @TableField("monthly_limit")
    private Long monthlyLimit;

    @TableField("valid_days")
    private Integer validDays;

    @TableField(value = "valid_from", jdbcType = JdbcType.TIMESTAMP, typeHandler = UtcInstantTypeHandler.class)
    private Instant validFrom;

    @TableField(value = "valid_to", jdbcType = JdbcType.TIMESTAMP, typeHandler = UtcInstantTypeHandler.class)
    private Instant validTo;

    @TableField("status")
    private String status;

    @TableField("lock_version")
    private Integer lockVersion;

    @TableField("create_by")
    private String createBy;

    @TableField(value = "create_time", jdbcType = JdbcType.TIMESTAMP, typeHandler = UtcInstantTypeHandler.class)
    private Instant createTime;

    @TableField("modify_by")
    private String modifyBy;

    @TableField(value = "modify_time", jdbcType = JdbcType.TIMESTAMP, typeHandler = UtcInstantTypeHandler.class)
    private Instant modifyTime;
}
