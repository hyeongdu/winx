package com.lge.winx.biz.biznodes.persistence.port;

import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import java.util.Optional;

public interface NodeStaffingUpdatePort {
    Optional<NodeModule> findModuleById(Long id);
    Optional<NodeWorkstream> findWorkstreamById(Long id);
    Optional<NodeProject> findProjectById(Long id);
    Optional<NodeInitiative> findInitiativeById(Long id);
}
