package com.lge.winx.biz.biznodes.persistence.adapter;

import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeFolder;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import com.lge.winx.biz.biznodes.persistence.port.NodeSelectQueryPort;
import com.lge.winx.biz.biznodes.persistence.repository.NodeInitiativeRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeFolderRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeModuleRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeProjectRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeWorkstreamRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class NodeSelectQueryAdapter implements NodeSelectQueryPort {

    private final NodeModuleRepository nodeModuleRepository;
    private final NodeWorkstreamRepository nodeWorkstreamRepository;
    private final NodeProjectRepository nodeProjectRepository;
    private final NodeInitiativeRepository nodeInitiativeRepository;
    private final NodeFolderRepository nodeFolderRepository;

    @Override
    public List<NodeFolder> findFoldersByBusinessId(Long businessId) {
        return nodeFolderRepository.findByNodeBusinessIdAndIsActiveTrue(businessId);
    }

    @Override
    public List<NodeModule> findModulesByBusinessId(Long businessId) {
        return nodeModuleRepository.findByNodeBusinessIdAndIsActiveTrue(businessId);
    }

    @Override
    public List<NodeModule> findModulesByFolderIds(List<Long> folderIds) {
        if (folderIds == null || folderIds.isEmpty()) {
            return List.of();
        }
        return nodeModuleRepository.findByNodeFolderIdInAndIsActiveTrue(folderIds);
    }

    @Override
    public List<NodeWorkstream> findWorkstreamsByModuleId(Long moduleId) {
        return nodeWorkstreamRepository.findByNodeModuleIdAndIsActiveTrue(moduleId);
    }

    @Override
    public List<NodeProject> findProjectsByWorkstreamId(Long workstreamId) {
        return nodeProjectRepository.findByNodeWorkstreamIdAndIsActiveTrue(workstreamId);
    }

    @Override
    public List<NodeInitiative> findInitiativesByWorkstreamId(Long workstreamId) {
        return nodeInitiativeRepository.findByNodeWorkstreamIdAndIsActiveTrue(workstreamId);
    }

    @Override
    public List<NodeInitiative> findInitiativesByProjectId(Long projectId) {
        return nodeInitiativeRepository.findByNodeProjectIdAndIsActiveTrue(projectId);
    }
}
