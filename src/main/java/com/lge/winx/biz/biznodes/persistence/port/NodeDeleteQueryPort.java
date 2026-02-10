package com.lge.winx.biz.biznodes.persistence.port;

import com.lge.winx.biz.biznodes.persistence.entity.NodeFolder;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import java.util.List;
import java.util.Optional;

public interface NodeDeleteQueryPort {
    Optional<NodeFolder> findFolderById(Long id);
    Optional<NodeModule> findModuleById(Long id);
    Optional<NodeWorkstream> findWorkstreamById(Long id);
    Optional<NodeProject> findProjectById(Long id);
    Optional<NodeInitiative> findInitiativeById(Long id);

    List<NodeModule> findModulesByFolderId(Long folderId);
    List<NodeWorkstream> findWorkstreamsByModuleIds(List<Long> moduleIds);
    List<NodeProject> findProjectsByWorkstreamIds(List<Long> workstreamIds);
    List<NodeInitiative> findInitiativesByProjectIds(List<Long> projectIds);
    List<NodeInitiative> findInitiativesByWorkstreamIds(List<Long> workstreamIds);

    List<Long> findModuleIdsByFolderId(Long folderId);
    List<Long> findWorkstreamIdsByModuleIds(List<Long> moduleIds);
    List<Long> findProjectIdsByWorkstreamIds(List<Long> workstreamIds);
    List<Long> findInitiativeIdsByProjectIds(List<Long> projectIds);
    List<Long> findInitiativeIdsByWorkstreamIds(List<Long> workstreamIds);

    void deactivateModulesByIds(List<Long> ids, String updId, java.time.LocalDateTime updDtm);
    void deactivateWorkstreamsByIds(List<Long> ids, String updId, java.time.LocalDateTime updDtm);
    void deactivateProjectsByIds(List<Long> ids, String updId, java.time.LocalDateTime updDtm);
    void deactivateInitiativesByIds(List<Long> ids, String updId, java.time.LocalDateTime updDtm);

    boolean existsActiveMeasuresByInitiativeIds(List<Long> initiativeIds);
}
