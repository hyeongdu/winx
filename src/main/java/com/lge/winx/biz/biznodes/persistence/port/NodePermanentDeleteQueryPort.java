package com.lge.winx.biz.biznodes.persistence.port;

import com.lge.winx.biz.biznodes.persistence.entity.NodeFolder;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import java.util.List;
import java.util.Optional;

public interface NodePermanentDeleteQueryPort {
    Optional<NodeFolder> findFolderById(Long id);

    Optional<NodeModule> findModuleById(Long id);

    Optional<NodeWorkstream> findWorkstreamById(Long id);

    Optional<NodeProject> findProjectById(Long id);

    Optional<NodeInitiative> findInitiativeById(Long id);

    boolean existsUnrestoredModuleHistoryByFolderIds(List<Long> folderIds, List<Long> excludedModuleIds);

    boolean existsUnrestoredWorkstreamHistoryByModuleIds(List<Long> moduleIds, List<Long> excludedWorkstreamIds);

    boolean existsUnrestoredProjectHistoryByWorkstreamIds(List<Long> workstreamIds, List<Long> excludedProjectIds);

    boolean existsUnrestoredInitiativeHistoryByProjectIds(List<Long> projectIds, List<Long> excludedInitiativeIds);

    boolean existsUnrestoredInitiativeHistoryByWorkstreamIds(List<Long> workstreamIds, List<Long> excludedInitiativeIds);

    boolean existsUnrestoredMeasureHistoryByInitiativeIds(List<Long> initiativeIds, List<Long> excludedMeasureIds);
}
