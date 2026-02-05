package com.lge.winx.biz.biznodes.persistence.port;

import java.util.Optional;

public interface NodeBusinessPathQueryPort {
    Optional<Long> findBusinessIdByFolderId(Long folderId);

    Optional<Long> findBusinessIdByModuleId(Long moduleId);

    Optional<Long> findBusinessIdByWorkstreamId(Long workstreamId);

    Optional<Long> findBusinessIdByProjectId(Long projectId);

    Optional<Long> findBusinessIdByInitiativeId(Long initiativeId);
}
