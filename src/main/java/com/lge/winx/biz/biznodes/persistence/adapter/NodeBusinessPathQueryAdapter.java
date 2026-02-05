package com.lge.winx.biz.biznodes.persistence.adapter;

import com.lge.winx.biz.biznodes.persistence.port.NodeBusinessPathQueryPort;
import com.lge.winx.biz.biznodes.persistence.query.NodeBusinessPathQuerydslRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class NodeBusinessPathQueryAdapter implements NodeBusinessPathQueryPort {

    private final NodeBusinessPathQuerydslRepository nodeBusinessPathQuerydslRepository;

    @Override
    public Optional<Long> findBusinessIdByFolderId(Long folderId) {
        return Optional.ofNullable(nodeBusinessPathQuerydslRepository.findBusinessIdByFolderId(folderId));
    }

    @Override
    public Optional<Long> findBusinessIdByModuleId(Long moduleId) {
        return Optional.ofNullable(nodeBusinessPathQuerydslRepository.findBusinessIdByModuleId(moduleId));
    }

    @Override
    public Optional<Long> findBusinessIdByWorkstreamId(Long workstreamId) {
        return Optional.ofNullable(nodeBusinessPathQuerydslRepository.findBusinessIdByWorkstreamId(workstreamId));
    }

    @Override
    public Optional<Long> findBusinessIdByProjectId(Long projectId) {
        return Optional.ofNullable(nodeBusinessPathQuerydslRepository.findBusinessIdByProjectId(projectId));
    }

    @Override
    public Optional<Long> findBusinessIdByInitiativeId(Long initiativeId) {
        return Optional.ofNullable(nodeBusinessPathQuerydslRepository.findBusinessIdByInitiativeId(initiativeId));
    }
}
