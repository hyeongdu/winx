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
}
