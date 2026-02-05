package com.lge.winx.biz.biznodes.persistence.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;

public interface NodeModuleRepository extends JpaRepository<NodeModule, Long> {
    java.util.Optional<NodeModule> findByIdAndIsActiveTrue(Long id);

    List<NodeModule> findByNodeBusinessIdAndIsActiveTrue(Long nodeBusinessId);

    List<NodeModule> findByNodeFolderIdInAndIsActiveTrue(List<Long> nodeFolderIds);

    boolean existsByNodeBusinessIdAndNameAndIsActiveTrueAndIdNot(Long nodeBusinessId, String name, Long id);

    boolean existsByNodeFolderIdAndNameAndIsActiveTrueAndIdNot(Long nodeFolderId, String name, Long id);
}
