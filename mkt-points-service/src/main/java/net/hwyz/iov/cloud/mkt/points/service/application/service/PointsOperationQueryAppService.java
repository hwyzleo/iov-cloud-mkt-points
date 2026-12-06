package net.hwyz.iov.cloud.mkt.points.service.application.service;

import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.points.service.application.assembler.PointsAssembler;
import net.hwyz.iov.cloud.mkt.points.service.common.util.PointsPageMapper;
import net.hwyz.iov.cloud.mkt.points.service.application.dto.result.PointsOperationResult;
import net.hwyz.iov.cloud.mkt.points.service.domain.model.PointsOperationSearchCriteria;
import net.hwyz.iov.cloud.mkt.points.service.domain.repository.PointsOperationRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 运营操作记录查询应用服务（D-006）。
 *
 * @author hwyz_leo
 */
@Service
@RequiredArgsConstructor
public class PointsOperationQueryAppService {

    private final PointsOperationRepository pointsOperationRepository;

    /**
     * 条件检索操作记录（物理分页）。
     *
     * @param criteria 检索条件
     * @return 操作记录
     */
    public List<PointsOperationResult> search(PointsOperationSearchCriteria criteria) {
        return PointsPageMapper.map(pointsOperationRepository.search(criteria), PointsAssembler::toOperationResult);
    }
}
