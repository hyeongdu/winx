package com.lge.winx.biz.biznodes.persistence.port;

import com.lge.winx.biz.biznodes.application.dto.NodeContextDto;
import java.util.Optional;

public interface NodeContextQueryPort {
    Optional<NodeContextDto> findModuleContext(Long moduleId);

    Optional<NodeContextDto> findWorkstreamContext(Long workstreamId);

    Optional<NodeContextDto> findProjectContext(Long projectId);

    Optional<NodeContextDto> findInitiativeContext(Long initiativeId);

    Optional<NodeContextDto> findMeasureContext(Long measureId);

    Optional<NodeContextDto> findBusinessContext(Long businessId);
}
