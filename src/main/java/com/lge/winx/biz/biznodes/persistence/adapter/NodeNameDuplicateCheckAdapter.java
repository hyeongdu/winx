package com.lge.winx.biz.biznodes.persistence.adapter;

import com.lge.winx.biz.biznodes.persistence.port.NodeNameDuplicateCheckPort;
import com.lge.winx.biz.biznodes.persistence.repository.NodeInitiativeRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeModuleRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeProjectRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeWorkstreamRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NodeNameDuplicateCheckAdapter implements NodeNameDuplicateCheckPort {

    private final NodeModuleRepository nodeModuleRepository;
    private final NodeWorkstreamRepository nodeWorkstreamRepository;
    private final NodeProjectRepository nodeProjectRepository;
    private final NodeInitiativeRepository nodeInitiativeRepository;
    private final NodeMeasureRepository nodeMeasureRepository;

    @Override
    public boolean existsModuleNameByBusinessId(Long businessId, String name, Long excludeId) {
        return nodeModuleRepository.existsByNodeBusinessIdAndNameAndIdNot(businessId, name, excludeId);
    }

    @Override
    public boolean existsModuleNameByFolderId(Long folderId, String name, Long excludeId) {
        return nodeModuleRepository.existsByNodeFolderIdAndNameAndIdNot(folderId, name, excludeId);
    }

    @Override
    public boolean existsWorkstreamNameByModuleId(Long moduleId, String name, Long excludeId) {
        return nodeWorkstreamRepository.existsByNodeModuleIdAndNameAndIdNot(moduleId, name, excludeId);
    }

    @Override
    public boolean existsProjectNameByWorkstreamId(Long workstreamId, String name, Long excludeId) {
        return nodeProjectRepository.existsByNodeWorkstreamIdAndNameAndIdNot(workstreamId, name, excludeId);
    }

    @Override
    public boolean existsInitiativeNameByWorkstreamId(Long workstreamId, String name, Long excludeId) {
        return nodeInitiativeRepository.existsByNodeWorkstreamIdAndNameAndIdNot(workstreamId, name, excludeId);
    }

    @Override
    public boolean existsInitiativeNameByProjectId(Long projectId, String name, Long excludeId) {
        return nodeInitiativeRepository.existsByNodeProjectIdAndNameAndIdNot(projectId, name, excludeId);
    }

    @Override
    public boolean existsMeasureNameByInitiativeId(Long initiativeId, String name, Long excludeId) {
        return nodeMeasureRepository.existsByNodeInitiativeIdAndNameAndIdNot(initiativeId, name, excludeId);
    }
}
