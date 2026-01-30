package com.lge.winx.biz.biznodes.persistence.adapter;

import com.lge.winx.biz.biznodes.persistence.entity.NodeBusiness;
import com.lge.winx.biz.biznodes.persistence.entity.NodeFolder;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import com.lge.winx.biz.biznodes.persistence.port.NodeTreeQueryPort;
import com.lge.winx.biz.biznodes.persistence.repository.NodeBusinessRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeFolderRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeInitiativeRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeModuleRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeProjectRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeWorkstreamRepository;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureRepository;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class NodeTreeQueryAdapter implements NodeTreeQueryPort {

    private final NodeBusinessRepository nodeBusinessRepository;
    private final NodeFolderRepository nodeFolderRepository;
    private final NodeModuleRepository nodeModuleRepository;
    private final NodeWorkstreamRepository nodeWorkstreamRepository;
    private final NodeProjectRepository nodeProjectRepository;
    private final NodeInitiativeRepository nodeInitiativeRepository;
    private final NodeMeasureRepository nodeMeasureRepository;

    @Override
    public Optional<NodeBusiness> findBusinessById(Long businessId) {
        return nodeBusinessRepository.findByIdAndIsActiveTrue(businessId);
    }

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
            return Collections.emptyList();
        }
        return nodeModuleRepository.findByNodeFolderIdInAndIsActiveTrue(folderIds);
    }

    @Override
    public List<NodeWorkstream> findWorkstreamsByModuleIds(List<Long> moduleIds) {
        if (moduleIds == null || moduleIds.isEmpty()) {
            return Collections.emptyList();
        }
        return nodeWorkstreamRepository.findByNodeModuleIdInAndIsActiveTrue(moduleIds);
    }

    @Override
    public List<NodeProject> findProjectsByWorkstreamIds(List<Long> workstreamIds) {
        if (workstreamIds == null || workstreamIds.isEmpty()) {
            return Collections.emptyList();
        }
        return nodeProjectRepository.findByNodeWorkstreamIdInAndIsActiveTrue(workstreamIds);
    }

    @Override
    public List<NodeInitiative> findInitiativesByWorkstreamIds(List<Long> workstreamIds) {
        if (workstreamIds == null || workstreamIds.isEmpty()) {
            return Collections.emptyList();
        }
        return nodeInitiativeRepository.findByNodeWorkstreamIdInAndIsActiveTrue(workstreamIds);
    }

    @Override
    public List<NodeInitiative> findInitiativesByProjectIds(List<Long> projectIds) {
        if (projectIds == null || projectIds.isEmpty()) {
            return Collections.emptyList();
        }
        return nodeInitiativeRepository.findByNodeProjectIdInAndIsActiveTrue(projectIds);
    }

    @Override
    public List<NodeMeasure> findMeasuresByInitiativeIds(List<Long> initiativeIds) {
        if (initiativeIds == null || initiativeIds.isEmpty()) {
            return Collections.emptyList();
        }
        return nodeMeasureRepository.findByNodeInitiativeIdInAndIsActiveTrue(initiativeIds);
    }
}
