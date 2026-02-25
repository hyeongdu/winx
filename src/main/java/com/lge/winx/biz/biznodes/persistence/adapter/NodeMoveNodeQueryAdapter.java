package com.lge.winx.biz.biznodes.persistence.adapter;

import com.lge.winx.biz.biznodes.persistence.entity.NodeBusiness;
import com.lge.winx.biz.biznodes.persistence.entity.NodeFolder;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import com.lge.winx.biz.biznodes.persistence.port.NodeMoveNodeQueryPort;
import com.lge.winx.biz.biznodes.persistence.query.NodeMoveLookupQuerydslRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeBusinessRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeFolderRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeInitiativeRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeModuleRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeProjectRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeWorkstreamRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NodeMoveNodeQueryAdapter implements NodeMoveNodeQueryPort {

    private final NodeBusinessRepository nodeBusinessRepository;
    private final NodeFolderRepository nodeFolderRepository;
    private final NodeModuleRepository nodeModuleRepository;
    private final NodeWorkstreamRepository nodeWorkstreamRepository;
    private final NodeProjectRepository nodeProjectRepository;
    private final NodeInitiativeRepository nodeInitiativeRepository;
    private final NodeMoveLookupQuerydslRepository nodeMoveLookupQuerydslRepository;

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
    public Long findModuleIdByWorkstreamId(Long workstreamId) {
        return nodeMoveLookupQuerydslRepository.findModuleIdByWorkstreamId(workstreamId).orElse(null);
    }

    @Override
    public Long findModuleIdByInitiativeId(Long initiativeId) {
        return nodeMoveLookupQuerydslRepository.findModuleIdByInitiativeId(initiativeId).orElse(null);
    }
}
