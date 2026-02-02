package com.lge.winx.biz.biznodes.persistence.adapter;

import com.lge.winx.biz.biznodes.persistence.entity.NodeBusiness;
import com.lge.winx.biz.biznodes.persistence.entity.NodeFolder;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import com.lge.winx.biz.biznodes.persistence.port.NodeStaffingNodeQueryPort;
import com.lge.winx.biz.biznodes.persistence.repository.NodeBusinessRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeFolderRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeInitiativeRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeModuleRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeProjectRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeWorkstreamRepository;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class NodeStaffingNodeQueryAdapter implements NodeStaffingNodeQueryPort {

    private final NodeBusinessRepository nodeBusinessRepository;
    private final NodeFolderRepository nodeFolderRepository;
    private final NodeModuleRepository nodeModuleRepository;
    private final NodeWorkstreamRepository nodeWorkstreamRepository;
    private final NodeProjectRepository nodeProjectRepository;
    private final NodeInitiativeRepository nodeInitiativeRepository;
    private final NodeMeasureRepository nodeMeasureRepository;

    @Override
    public Optional<NodeBusiness> findBusinessById(Long businessId) {
        return nodeBusinessRepository.findById(businessId);
    }

    @Override
    public Optional<NodeFolder> findFolderById(Long folderId) {
        return nodeFolderRepository.findById(folderId);
    }

    @Override
    public Optional<NodeModule> findModuleById(Long moduleId) {
        return nodeModuleRepository.findById(moduleId);
    }

    @Override
    public Optional<NodeWorkstream> findWorkstreamById(Long workstreamId) {
        return nodeWorkstreamRepository.findById(workstreamId);
    }

    @Override
    public Optional<NodeProject> findProjectById(Long projectId) {
        return nodeProjectRepository.findById(projectId);
    }

    @Override
    public Optional<NodeInitiative> findInitiativeById(Long initiativeId) {
        return nodeInitiativeRepository.findById(initiativeId);
    }

    @Override
    public Optional<NodeMeasure> findMeasureById(Long measureId) {
        return nodeMeasureRepository.findById(measureId);
    }
}
