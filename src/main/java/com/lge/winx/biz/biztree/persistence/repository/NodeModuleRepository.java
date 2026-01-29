package com.lge.winx.biz.biztree.persistence.repository;

import com.lge.winx.biz.biztree.persistence.entity.NodeModule;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NodeModuleRepository extends JpaRepository<NodeModule, Long> {
    List<NodeModule> findByNodeBusinessIdAndIsActiveTrue(Long nodeBusinessId);
    List<NodeModule> findByNodeFolderIdInAndIsActiveTrue(List<Long> nodeFolderIds);
}
