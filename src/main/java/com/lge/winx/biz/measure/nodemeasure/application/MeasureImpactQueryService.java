package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureImpactQueryUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.query.NodeMeasureMoveQueryRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MeasureImpactQueryService implements MeasureImpactQueryUseCase {

    private final NodeMeasureRepository nodeMeasureRepository;
    private final NodeMeasureMoveQueryRepository nodeMeasureMoveQueryRepository;

    @Override
    public Optional<NodeMeasure> findMeasureById(Long id) {
        return nodeMeasureRepository.findById(id);
    }

    @Override
    public List<NodeMeasure> findActiveMeasuresByModuleId(Long moduleId) {
        return nodeMeasureMoveQueryRepository.findActiveByModuleId(moduleId);
    }

    @Override
    public List<NodeMeasure> findActiveMeasuresByWorkstreamId(Long workstreamId) {
        return nodeMeasureMoveQueryRepository.findActiveByWorkstreamId(workstreamId);
    }

    @Override
    public List<NodeMeasure> findActiveMeasuresByProjectId(Long projectId) {
        return nodeMeasureMoveQueryRepository.findActiveByProjectId(projectId);
    }

    @Override
    public List<NodeMeasure> findActiveMeasuresByInitiativeId(Long initiativeId) {
        return nodeMeasureMoveQueryRepository.findActiveByInitiativeId(initiativeId);
    }
}
