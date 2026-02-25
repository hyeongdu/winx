package com.lge.winx.biz.measure.shared.persistence.repository.query;

import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import java.util.List;

public interface NodeMeasureMoveQueryRepository {
    List<NodeMeasure> findActiveByModuleId(Long moduleId);

    List<NodeMeasure> findActiveByWorkstreamId(Long workstreamId);

    List<NodeMeasure> findActiveByProjectId(Long projectId);

    List<NodeMeasure> findActiveByInitiativeId(Long initiativeId);
}

