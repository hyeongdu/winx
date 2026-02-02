package com.lge.winx.biz.biznodes.persistence.port;

import com.lge.winx.biz.biznodes.persistence.entity.NodeBusiness;
import com.lge.winx.biz.biznodes.persistence.entity.NodeFolder;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import java.util.Optional;

public interface NodeStaffingNodeQueryPort {
    Optional<NodeBusiness> findBusinessById(Long businessId);

    Optional<NodeFolder> findFolderById(Long folderId);

    Optional<NodeModule> findModuleById(Long moduleId);

    Optional<NodeWorkstream> findWorkstreamById(Long workstreamId);

    Optional<NodeProject> findProjectById(Long projectId);

    Optional<NodeInitiative> findInitiativeById(Long initiativeId);

    Optional<NodeMeasure> findMeasureById(Long measureId);
}
