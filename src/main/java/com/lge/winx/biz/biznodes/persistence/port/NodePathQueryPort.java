package com.lge.winx.biz.biznodes.persistence.port;

import com.lge.winx.biz.biznodes.application.dto.NodePathContextDto;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface NodePathQueryPort {
    Optional<NodePathContextDto> findFolderPath(Long folderId);
    Map<Long, NodePathContextDto> findFolderPaths(List<Long> folderIds);
    Optional<NodePathContextDto> findModulePath(Long moduleId);
    Map<Long, NodePathContextDto> findModulePaths(List<Long> moduleIds);
    Optional<NodePathContextDto> findWorkstreamPath(Long workstreamId);
    Map<Long, NodePathContextDto> findWorkstreamPaths(List<Long> workstreamIds);
    Optional<NodePathContextDto> findProjectPath(Long projectId);
    Map<Long, NodePathContextDto> findProjectPaths(List<Long> projectIds);
    Optional<NodePathContextDto> findInitiativePath(Long initiativeId);
    Map<Long, NodePathContextDto> findInitiativePaths(List<Long> initiativeIds);
    Optional<NodePathContextDto> findMeasurePath(Long measureId);
    Map<Long, NodePathContextDto> findMeasurePaths(List<Long> measureIds);
    Optional<NodePathContextDto> findBusinessPath(Long businessId);
}
