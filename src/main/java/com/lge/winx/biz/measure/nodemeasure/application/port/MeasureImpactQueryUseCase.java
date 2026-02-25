package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import java.util.List;
import java.util.Optional;

public interface MeasureImpactQueryUseCase {
    Optional<NodeMeasure> findMeasureById(Long id);

    List<NodeMeasure> findActiveMeasuresByModuleId(Long moduleId);
    List<NodeMeasure> findActiveMeasuresByWorkstreamId(Long workstreamId);
    List<NodeMeasure> findActiveMeasuresByProjectId(Long projectId);
    List<NodeMeasure> findActiveMeasuresByInitiativeId(Long initiativeId);
}
