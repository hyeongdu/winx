package com.lge.winx.biz.biznodes.persistence.adapter;

import com.lge.winx.biz.biznodes.application.dto.NodeContextDto;
import com.lge.winx.biz.biznodes.persistence.port.NodeContextQueryPort;
import com.lge.winx.biz.biznodes.persistence.query.NodeContextQuerydslRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class NodeContextQueryAdapter implements NodeContextQueryPort {

    private final NodeContextQuerydslRepository nodeContextQuerydslRepository;

    @Override
    public Optional<NodeContextDto> findModuleContext(Long moduleId) {
        return nodeContextQuerydslRepository.findModuleContext(moduleId);
    }

    @Override
    public Optional<NodeContextDto> findWorkstreamContext(Long workstreamId) {
        return nodeContextQuerydslRepository.findWorkstreamContext(workstreamId);
    }

    @Override
    public Optional<NodeContextDto> findProjectContext(Long projectId) {
        return nodeContextQuerydslRepository.findProjectContext(projectId);
    }

    @Override
    public Optional<NodeContextDto> findInitiativeContext(Long initiativeId) {
        return nodeContextQuerydslRepository.findInitiativeContext(initiativeId);
    }

    @Override
    public Optional<NodeContextDto> findMeasureContext(Long measureId) {
        return nodeContextQuerydslRepository.findMeasureContext(measureId);
    }

    @Override
    public Optional<NodeContextDto> findBusinessContext(Long businessId) {
        return nodeContextQuerydslRepository.findBusinessContext(businessId);
    }
}
