package com.lge.winx.biz.biznodes.persistence.port;

import com.lge.winx.biz.biznodes.persistence.entity.NodeBusiness;
import com.lge.winx.biz.biznodes.persistence.entity.NodeFolder;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import java.util.List;
import java.util.Optional;

public interface NodeMovePort {
    Optional<NodeBusiness> findBusinessById(Long id);
    Optional<NodeFolder> findFolderById(Long id);
    Optional<NodeModule> findModuleById(Long id);
    Optional<NodeWorkstream> findWorkstreamById(Long id);
    Optional<NodeProject> findProjectById(Long id);
    Optional<NodeInitiative> findInitiativeById(Long id);
    Optional<NodeMeasure> findMeasureById(Long id);
    List<NodeMeasure> findActiveMeasuresByModuleId(Long moduleId);
    List<NodeMeasure> findActiveMeasuresByWorkstreamId(Long workstreamId);
    List<NodeMeasure> findActiveMeasuresByProjectId(Long projectId);
    List<NodeMeasure> findActiveMeasuresByInitiativeId(Long initiativeId);

    boolean existsModuleNameByBusinessId(Long businessId, String name, Long excludeId);
    boolean existsModuleNameByFolderId(Long folderId, String name, Long excludeId);
    boolean existsWorkstreamNameByModuleId(Long moduleId, String name, Long excludeId);
    boolean existsProjectNameByWorkstreamId(Long workstreamId, String name, Long excludeId);
    boolean existsInitiativeNameByWorkstreamId(Long workstreamId, String name, Long excludeId);
    boolean existsInitiativeNameByProjectId(Long projectId, String name, Long excludeId);
    boolean existsMeasureNameByInitiativeId(Long initiativeId, String name, Long excludeId);
}
