package com.lge.winx.biz.biznodes.persistence.adapter;

import com.lge.winx.biz.biznodes.persistence.entity.NodeFolder;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import com.lge.winx.biz.biznodes.persistence.port.NodePermanentDeleteQueryPort;
import com.lge.winx.biz.biznodes.persistence.query.NodePermanentDeleteQuerydslRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeFolderRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeInitiativeRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeModuleRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeProjectRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeWorkstreamRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class NodePermanentDeleteQueryAdapter implements NodePermanentDeleteQueryPort {

    private final NodeFolderRepository nodeFolderRepository;
    private final NodeModuleRepository nodeModuleRepository;
    private final NodeWorkstreamRepository nodeWorkstreamRepository;
    private final NodeProjectRepository nodeProjectRepository;
    private final NodeInitiativeRepository nodeInitiativeRepository;
    private final NodePermanentDeleteQuerydslRepository nodePermanentDeleteQuerydslRepository;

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
    public boolean existsUnrestoredModuleHistoryByFolderIds(List<Long> folderIds, List<Long> excludedModuleIds) {
        return nodePermanentDeleteQuerydslRepository.existsUnrestoredModuleHistoryByFolderIds(folderIds, excludedModuleIds);
    }

    @Override
    public boolean existsUnrestoredWorkstreamHistoryByModuleIds(List<Long> moduleIds, List<Long> excludedWorkstreamIds) {
        return nodePermanentDeleteQuerydslRepository.existsUnrestoredWorkstreamHistoryByModuleIds(moduleIds, excludedWorkstreamIds);
    }

    @Override
    public boolean existsUnrestoredProjectHistoryByWorkstreamIds(List<Long> workstreamIds, List<Long> excludedProjectIds) {
        return nodePermanentDeleteQuerydslRepository.existsUnrestoredProjectHistoryByWorkstreamIds(workstreamIds, excludedProjectIds);
    }

    @Override
    public boolean existsUnrestoredInitiativeHistoryByProjectIds(List<Long> projectIds, List<Long> excludedInitiativeIds) {
        return nodePermanentDeleteQuerydslRepository.existsUnrestoredInitiativeHistoryByProjectIds(projectIds, excludedInitiativeIds);
    }

    @Override
    public boolean existsUnrestoredInitiativeHistoryByWorkstreamIds(List<Long> workstreamIds, List<Long> excludedInitiativeIds) {
        return nodePermanentDeleteQuerydslRepository.existsUnrestoredInitiativeHistoryByWorkstreamIds(workstreamIds, excludedInitiativeIds);
    }

    @Override
    public boolean existsUnrestoredMeasureHistoryByInitiativeIds(List<Long> initiativeIds, List<Long> excludedMeasureIds) {
        return nodePermanentDeleteQuerydslRepository.existsUnrestoredMeasureHistoryByInitiativeIds(initiativeIds, excludedMeasureIds);
    }
}
