package net.hwyz.iov.cloud.mkt.points.service.adapter.web.vo.request;

import lombok.Data;

/**
 * 到期清算手动触发请求。
 *
 * @author hwyz_leo
 */
@Data
public class PointsExpireRunRequest {

    /**
     * 单批上限（空则用服务配置）
     */
    private Integer batchSize;
}
