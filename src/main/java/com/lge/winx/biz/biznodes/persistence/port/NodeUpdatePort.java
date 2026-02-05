package com.lge.winx.biz.biznodes.persistence.port;

import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import java.util.Optional;

public interface NodeUpdatePort {
    Optional<NodeModule> findModuleById(Long id);
    Optional<NodeWorkstream> findWorkstreamById(Long id);
    Optional<NodeProject> findProjectById(Long id);
    Optional<NodeInitiative> findInitiativeById(Long id);

    boolean existsModuleNameByBusinessId(Long businessId, String name, Long excludeId);
    boolean existsModuleNameByFolderId(Long folderId, String name, Long excludeId);
    boolean existsWorkstreamNameByModuleId(Long moduleId, String name, Long excludeId);
    boolean existsProjectNameByWorkstreamId(Long workstreamId, String name, Long excludeId);
    boolean existsInitiativeNameByWorkstreamId(Long workstreamId, String name, Long excludeId);
    boolean existsInitiativeNameByProjectId(Long projectId, String name, Long excludeId);
}
