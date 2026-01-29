package com.lge.winx.biz.biztree.persistence.port;

import com.lge.winx.biz.biztree.persistence.entity.NodeBusiness;
import com.lge.winx.biz.biztree.persistence.entity.NodeFolder;
import com.lge.winx.biz.biztree.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biztree.persistence.entity.NodeModule;
import com.lge.winx.biz.biztree.persistence.entity.NodeProject;
import com.lge.winx.biz.biztree.persistence.entity.NodeWorkstream;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import java.util.List;
import java.util.Optional;

public interface NodeTreeQueryPort {
    Optional<NodeBusiness> findBusinessById(Long businessId);
    List<NodeFolder> findFoldersByBusinessId(Long businessId);
    List<NodeModule> findModulesByBusinessId(Long businessId);
    List<NodeModule> findModulesByFolderIds(List<Long> folderIds);
    List<NodeWorkstream> findWorkstreamsByModuleIds(List<Long> moduleIds);
    List<NodeProject> findProjectsByWorkstreamIds(List<Long> workstreamIds);
    List<NodeInitiative> findInitiativesByWorkstreamIds(List<Long> workstreamIds);
    List<NodeInitiative> findInitiativesByProjectIds(List<Long> projectIds);
    List<NodeMeasure> findMeasuresByInitiativeIds(List<Long> initiativeIds);
}
