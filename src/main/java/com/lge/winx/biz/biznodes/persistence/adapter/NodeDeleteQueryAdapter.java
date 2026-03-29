package com.lge.winx.biz.biznodes.persistence.adapter;

import com.lge.winx.biz.biznodes.persistence.entity.NodeFolder;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import com.lge.winx.biz.biznodes.persistence.port.NodeDeleteQueryPort;
import com.lge.winx.biz.biznodes.persistence.port.NodeMoveNameCheckPort;
import com.lge.winx.biz.biznodes.persistence.repository.NodeFolderRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeInitiativeRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeModuleRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeProjectRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeWorkstreamRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class NodeDeleteQueryAdapter implements NodeDeleteQueryPort {

    private final NodeFolderRepository nodeFolderRepository;
    private final NodeModuleRepository nodeModuleRepository;
    private final NodeWorkstreamRepository nodeWorkstreamRepository;
    private final NodeProjectRepository nodeProjectRepository;
    private final NodeInitiativeRepository nodeInitiativeRepository;
    private final NodeMeasureRepository nodeMeasureRepository;
    private final NodeMoveNameCheckPort nodeMoveNameCheckPort; // ✅ 재활용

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
    public List<NodeModule> findModulesByFolderId(Long folderId) {
        return nodeModuleRepository.findByNodeFolderIdAndIsActiveTrue(folderId);
    }

    @Override
    public List<NodeWorkstream> findWorkstreamsByModuleIds(List<Long> moduleIds) {
        return nodeWorkstreamRepository.findByNodeModuleIdInAndIsActiveTrue(moduleIds);
    }

    @Override
    public List<NodeProject> findProjectsByWorkstreamIds(List<Long> workstreamIds) {
        return nodeProjectRepository.findByNodeWorkstreamIdInAndIsActiveTrue(workstreamIds);
    }

    @Override
    public List<NodeInitiative> findInitiativesByProjectIds(List<Long> projectIds) {
        return nodeInitiativeRepository.findByNodeProjectIdInAndIsActiveTrue(projectIds);
    }

    @Override
    public List<NodeInitiative> findInitiativesByWorkstreamIds(List<Long> workstreamIds) {
        return nodeInitiativeRepository.findByNodeWorkstreamIdInAndIsActiveTrue(workstreamIds);
    }

    @Override
    public List<Long> findModuleIdsByFolderId(Long folderId) {
        return nodeModuleRepository.findIdsByNodeFolderIdAndIsActiveTrue(folderId);
    }

    @Override
    public List<Long> findWorkstreamIdsByModuleIds(List<Long> moduleIds) {
        return nodeWorkstreamRepository.findIdsByNodeModuleIdInAndIsActiveTrue(moduleIds);
    }

    @Override
    public List<Long> findProjectIdsByWorkstreamIds(List<Long> workstreamIds) {
        return nodeProjectRepository.findIdsByNodeWorkstreamIdInAndIsActiveTrue(workstreamIds);
    }

    @Override
    public List<Long> findInitiativeIdsByProjectIds(List<Long> projectIds) {
        return nodeInitiativeRepository.findIdsByNodeProjectIdInAndIsActiveTrue(projectIds);
    }

    @Override
    public List<Long> findInitiativeIdsByWorkstreamIds(List<Long> workstreamIds) {
        return nodeInitiativeRepository.findIdsByNodeWorkstreamIdInAndIsActiveTrue(workstreamIds);
    }

    @Override
    public void deactivateModulesByIds(List<Long> ids, String updId, LocalDateTime updDtm) {
        if (ids == null || ids.isEmpty()) return;
        nodeModuleRepository.deactivateByIds(ids, updId, updDtm);
    }

    @Override
    public void deactivateWorkstreamsByIds(List<Long> ids, String updId, LocalDateTime updDtm) {
        if (ids == null || ids.isEmpty()) return;
        nodeWorkstreamRepository.deactivateByIds(ids, updId, updDtm);
    }

    @Override
    public void deactivateProjectsByIds(List<Long> ids, String updId, LocalDateTime updDtm) {
        if (ids == null || ids.isEmpty()) return;
        nodeProjectRepository.deactivateByIds(ids, updId, updDtm);
    }

    @Override
    public void deactivateInitiativesByIds(List<Long> ids, String updId, LocalDateTime updDtm) {
        if (ids == null || ids.isEmpty()) return;
        nodeInitiativeRepository.deactivateByIds(ids, updId, updDtm);
    }

    @Override
    public boolean existsActiveMeasuresByInitiativeIds(List<Long> initiativeIds) {
        return nodeMeasureRepository.existsByNodeInitiativeIdInAndIsActiveTrue(initiativeIds);
    }

    // ✅ Restore용 중복 검사 — NodeMoveNameCheckPort 재활용 (excludeId로 자기 자신 제외)
    @Override
    public boolean existsActiveModuleNameByFolderId(Long folderId, String name, Long excludeModuleId) {
        return nodeMoveNameCheckPort.existsModuleNameByFolderId(folderId, name, excludeModuleId);
    }

    @Override
    public boolean existsActiveModuleNameByBusinessId(Long businessId, String name, Long excludeModuleId) {
        return nodeMoveNameCheckPort.existsModuleNameByBusinessId(businessId, name, excludeModuleId);
    }

    @Override
    public boolean existsActiveWorkstreamNameByModuleId(Long moduleId, String name, Long excludeWorkstreamId) {
        return nodeMoveNameCheckPort.existsWorkstreamNameByModuleId(moduleId, name, excludeWorkstreamId);
    }

    @Override
    public boolean existsActiveProjectNameByWorkstreamId(Long workstreamId, String name, Long excludeProjectId) {
        return nodeMoveNameCheckPort.existsProjectNameByWorkstreamId(workstreamId, name, excludeProjectId);
    }

    @Override
    public boolean existsActiveInitiativeNameByProjectId(Long projectId, String name, Long excludeInitiativeId) {
        return nodeMoveNameCheckPort.existsInitiativeNameByProjectId(projectId, name, excludeInitiativeId);
    }

    @Override
    public boolean existsActiveInitiativeNameByWorkstreamId(Long workstreamId, String name, Long excludeInitiativeId) {
        return nodeMoveNameCheckPort.existsInitiativeNameByWorkstreamId(workstreamId, name, excludeInitiativeId);
    }

    @Override
    public boolean existsActiveMeasureNameByInitiativeId(Long initiativeId, String name, Long excludeMeasureId) {
        return nodeMoveNameCheckPort.existsMeasureNameByInitiativeId(initiativeId, name, excludeMeasureId);
    }
}