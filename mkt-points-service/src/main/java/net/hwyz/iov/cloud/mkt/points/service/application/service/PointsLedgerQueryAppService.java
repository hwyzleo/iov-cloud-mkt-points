package net.hwyz.iov.cloud.mkt.points.service.application.service;

import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.points.service.application.assembler.PointsAssembler;
import net.hwyz.iov.cloud.mkt.points.service.common.util.PointsPageMapper;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsLedgerResult;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsLedgerSearchCriteria;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsLedgerRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 积分流水查询应用服务（US-004）：查询不改变任何余额状态。
 *
 * @author hwyz_leo
 */
@Service
@RequiredArgsConstructor
public class PointsLedgerQueryAppService {

    private final PointsLedgerRepository pointsLedgerRepository;

    /**
     * 条件检索流水（物理分页）。
     *
     * @param criteria 检索条件
     * @return 流水列表
     */
    public List<PointsLedgerResult> search(PointsLedgerSearchCriteria criteria) {
        return PointsPageMapper.map(pointsLedgerRepository.search(criteria), PointsAssembler::toLedgerResult);
    }
}
