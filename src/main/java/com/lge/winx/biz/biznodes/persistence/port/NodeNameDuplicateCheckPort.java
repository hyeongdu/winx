package com.lge.winx.biz.biznodes.persistence.port;

public interface NodeNameDuplicateCheckPort {
    boolean existsModuleNameByBusinessId(Long businessId, String name, Long excludeId);
    boolean existsModuleNameByFolderId(Long folderId, String name, Long excludeId);
    boolean existsWorkstreamNameByModuleId(Long moduleId, String name, Long excludeId);
    boolean existsProjectNameByWorkstreamId(Long workstreamId, String name, Long excludeId);
    boolean existsInitiativeNameByWorkstreamId(Long workstreamId, String name, Long excludeId);
    boolean existsInitiativeNameByProjectId(Long projectId, String name, Long excludeId);
    boolean existsMeasureNameByInitiativeId(Long initiativeId, String name, Long excludeId);
}
