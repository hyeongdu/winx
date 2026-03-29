package com.lge.winx.biz.biznodes.persistence.port;

import com.lge.winx.biz.biznodes.persistence.entity.NodeBusiness;
import com.lge.winx.biz.biznodes.persistence.entity.NodeFolder;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import java.util.Optional;

public interface NodeCreatePort {
    Optional<NodeBusiness> findBusiness(Long businessId);

    Optional<NodeFolder> findFolder(Long folderId);

    Optional<NodeModule> findModule(Long moduleId);

    Optional<NodeWorkstream> findWorkstream(Long workstreamId);

    Optional<NodeProject> findProject(Long projectId);

    Optional<NodeInitiative> findInitiative(Long initiativeId);

    Long saveModule(NodeModule module);

    Long saveWorkstream(NodeWorkstream workstream);

    Long saveProject(NodeProject project);

    Long saveInitiative(NodeInitiative initiative);

    // MODULE
    boolean existsModuleNameByFolderId(Long folderId, String name);
    boolean existsModuleNameByBusinessId(Long businessId, String name);

    // WORKSTREAM
    boolean existsWorkstreamNameByModuleId(Long moduleId, String name);

    // PROJECT
    boolean existsProjectNameByWorkstreamId(Long workstreamId, String name);

    // INITIATIVE
    boolean existsInitiativeNameByProjectId(Long projectId, String name);
    boolean existsInitiativeNameByWorkstreamId(Long workstreamId, String name);

    // MEASURE
    boolean existsMeasureNameByInitiativeId(Long initiativeId, String name);    
}
