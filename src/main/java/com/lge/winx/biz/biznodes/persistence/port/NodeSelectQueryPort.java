package com.lge.winx.biz.biznodes.persistence.port;

import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeFolder;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import java.util.List;

public interface NodeSelectQueryPort {
    List<NodeFolder> findFoldersByBusinessId(Long businessId);
    List<NodeModule> findModulesByBusinessId(Long businessId);
    List<NodeModule> findModulesByFolderIds(List<Long> folderIds);
    List<NodeWorkstream> findWorkstreamsByModuleId(Long moduleId);
    List<NodeProject> findProjectsByWorkstreamId(Long workstreamId);
    List<NodeInitiative> findInitiativesByWorkstreamId(Long workstreamId);
    List<NodeInitiative> findInitiativesByProjectId(Long projectId);
}
