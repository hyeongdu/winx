package com.lge.winx.biz.biznodes.persistence.adapter;

import com.lge.winx.biz.biznodes.persistence.entity.NodeBusiness;
import com.lge.winx.biz.biznodes.persistence.entity.NodeFolder;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import com.lge.winx.biz.biznodes.persistence.port.NodeMovePort;
import com.lge.winx.biz.biznodes.persistence.repository.NodeBusinessRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeFolderRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeInitiativeRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeModuleRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeProjectRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeWorkstreamRepository;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.query.NodeMeasureMoveQueryRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NodeMoveAdapter implements NodeMovePort {

    private final NodeBusinessRepository nodeBusinessRepository;
    private final NodeFolderRepository nodeFolderRepository;
    private final NodeModuleRepository nodeModuleRepository;
    private final NodeWorkstreamRepository nodeWorkstreamRepository;
    private final NodeProjectRepository nodeProjectRepository;
    private final NodeInitiativeRepository nodeInitiativeRepository;
    private final NodeMeasureRepository nodeMeasureRepository;
    private final NodeMeasureMoveQueryRepository nodeMeasureMoveQueryRepository;

    @Override
    public Optional<NodeBusiness> findBusinessById(Long id) {
        return nodeBusinessRepository.findById(id);
    }

    @Override
    public Optional<NodeFolder> findFolderById(Long id) {
        return nodeFolderRepository.findById(id);
    }

    @Override
    public Optional<NodeModule> findModuleById(Long id) {
        return nodeModuleRepository.findById(id);
    }

    @Override
    public Optional<NodeWorkstream> findWorkstreamById(Long id) {
        return nodeWorkstreamRepository.findById(id);
    }

    @Override
    public Optional<NodeProject> findProjectById(Long id) {
        return nodeProjectRepository.findById(id);
    }

    @Override
    public Optional<NodeInitiative> findInitiativeById(Long id) {
        return nodeInitiativeRepository.findById(id);
    }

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

    @Override
    public boolean existsModuleNameByBusinessId(Long businessId, String name, Long excludeId) {
        return nodeModuleRepository.existsByNodeBusinessIdAndNameAndIsActiveTrueAndIdNot(businessId, name, excludeId);
    }

    @Override
    public boolean existsModuleNameByFolderId(Long folderId, String name, Long excludeId) {
        return nodeModuleRepository.existsByNodeFolderIdAndNameAndIsActiveTrueAndIdNot(folderId, name, excludeId);
    }

    @Override
    public boolean existsWorkstreamNameByModuleId(Long moduleId, String name, Long excludeId) {
        return nodeWorkstreamRepository.existsByNodeModuleIdAndNameAndIsActiveTrueAndIdNot(moduleId, name, excludeId);
    }

    @Override
    public boolean existsProjectNameByWorkstreamId(Long workstreamId, String name, Long excludeId) {
        return nodeProjectRepository.existsByNodeWorkstreamIdAndNameAndIsActiveTrueAndIdNot(
                workstreamId, name, excludeId);
    }

    @Override
    public boolean existsInitiativeNameByWorkstreamId(Long workstreamId, String name, Long excludeId) {
        return nodeInitiativeRepository.existsByNodeWorkstreamIdAndNameAndIsActiveTrueAndIdNot(
                workstreamId, name, excludeId);
    }

    @Override
    public boolean existsInitiativeNameByProjectId(Long projectId, String name, Long excludeId) {
        return nodeInitiativeRepository.existsByNodeProjectIdAndNameAndIsActiveTrueAndIdNot(
                projectId, name, excludeId);
    }

    @Override
    public boolean existsMeasureNameByInitiativeId(Long initiativeId, String name, Long excludeId) {
        return nodeMeasureRepository.existsByNodeInitiativeIdAndNameAndIdNot(initiativeId, name, excludeId);
    }
}
