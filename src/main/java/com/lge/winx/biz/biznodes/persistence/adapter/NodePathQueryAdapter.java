package com.lge.winx.biz.biznodes.persistence.adapter;

import com.lge.winx.biz.biznodes.application.dto.NodePathContextDto;
import com.lge.winx.biz.biznodes.persistence.port.NodePathQueryPort;
import com.lge.winx.biz.biznodes.persistence.query.NodePathQuerydslRepository;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NodePathQueryAdapter implements NodePathQueryPort {

    private final NodePathQuerydslRepository nodePathQuerydslRepository;

    @Override
    public Optional<NodePathContextDto> findFolderPath(Long folderId) {
        return nodePathQuerydslRepository.findFolderPath(folderId);
    }

    @Override
    public Map<Long, NodePathContextDto> findFolderPaths(List<Long> folderIds) {
        return nodePathQuerydslRepository.findFolderPaths(folderIds);
    }

    @Override
    public Optional<NodePathContextDto> findModulePath(Long moduleId) {
        return nodePathQuerydslRepository.findModulePath(moduleId);
    }

    @Override
    public Map<Long, NodePathContextDto> findModulePaths(List<Long> moduleIds) {
        return nodePathQuerydslRepository.findModulePaths(moduleIds);
    }

    @Override
    public Optional<NodePathContextDto> findWorkstreamPath(Long workstreamId) {
        return nodePathQuerydslRepository.findWorkstreamPath(workstreamId);
    }

    @Override
    public Map<Long, NodePathContextDto> findWorkstreamPaths(List<Long> workstreamIds) {
        return nodePathQuerydslRepository.findWorkstreamPaths(workstreamIds);
    }

    @Override
    public Optional<NodePathContextDto> findProjectPath(Long projectId) {
        return nodePathQuerydslRepository.findProjectPath(projectId);
    }

    @Override
    public Map<Long, NodePathContextDto> findProjectPaths(List<Long> projectIds) {
        return nodePathQuerydslRepository.findProjectPaths(projectIds);
    }

    @Override
    public Optional<NodePathContextDto> findInitiativePath(Long initiativeId) {
        return nodePathQuerydslRepository.findInitiativePath(initiativeId);
    }

    @Override
    public Map<Long, NodePathContextDto> findInitiativePaths(List<Long> initiativeIds) {
        return nodePathQuerydslRepository.findInitiativePaths(initiativeIds);
    }

    @Override
    public Optional<NodePathContextDto> findMeasurePath(Long measureId) {
        return nodePathQuerydslRepository.findMeasurePath(measureId);
    }

    @Override
    public Map<Long, NodePathContextDto> findMeasurePaths(List<Long> measureIds) {
        return nodePathQuerydslRepository.findMeasurePaths(measureIds);
    }

    @Override
    public Optional<NodePathContextDto> findBusinessPath(Long businessId) {
        return nodePathQuerydslRepository.findBusinessPath(businessId);
    }
}
