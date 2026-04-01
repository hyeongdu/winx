package com.lge.winx.biz.biznodes.persistence.adapter;

import com.lge.winx.biz.biznodes.persistence.entity.NodeBusiness;
import com.lge.winx.biz.biznodes.persistence.entity.NodeFolder;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import com.lge.winx.biz.biznodes.persistence.port.NodeCreatePort;
import com.lge.winx.biz.biznodes.persistence.repository.NodeBusinessRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeFolderRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeInitiativeRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeModuleRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeProjectRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeWorkstreamRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class NodeCreateAdapter implements NodeCreatePort {

    private final NodeBusinessRepository nodeBusinessRepository;
    private final NodeFolderRepository nodeFolderRepository;
    private final NodeModuleRepository nodeModuleRepository;
    private final NodeWorkstreamRepository nodeWorkstreamRepository;
    private final NodeProjectRepository nodeProjectRepository;
    private final NodeInitiativeRepository nodeInitiativeRepository;

    @Override
    public Optional<NodeBusiness> findBusiness(Long businessId) {
        return nodeBusinessRepository.findByIdAndIsActiveTrue(businessId);
    }

    @Override
    public Optional<NodeFolder> findFolder(Long folderId) {
        return nodeFolderRepository.findByIdAndIsActiveTrue(folderId);
    }

    @Override
    public Optional<NodeModule> findModule(Long moduleId) {
        return nodeModuleRepository.findByIdAndIsActiveTrue(moduleId);
    }

    @Override
    public Optional<NodeWorkstream> findWorkstream(Long workstreamId) {
        return nodeWorkstreamRepository.findByIdAndIsActiveTrue(workstreamId);
    }

    @Override
    public Optional<NodeProject> findProject(Long projectId) {
        return nodeProjectRepository.findByIdAndIsActiveTrue(projectId);
    }

    @Override
    public Optional<NodeInitiative> findInitiative(Long initiativeId) {
        return nodeInitiativeRepository.findByIdAndIsActiveTrue(initiativeId);
    }

    @Override
    public Long saveModule(NodeModule module) {
        return nodeModuleRepository.save(module).getId();
    }

    @Override
    public Long saveWorkstream(NodeWorkstream workstream) {
        return nodeWorkstreamRepository.save(workstream).getId();
    }

    @Override
    public Long saveProject(NodeProject project) {
        return nodeProjectRepository.save(project).getId();
    }

    @Override
    public Long saveInitiative(NodeInitiative initiative) {
        return nodeInitiativeRepository.save(initiative).getId();
    }
}

