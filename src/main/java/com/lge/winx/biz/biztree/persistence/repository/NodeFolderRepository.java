package com.lge.winx.biz.biztree.persistence.repository;

import com.lge.winx.biz.biztree.persistence.entity.NodeFolder;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NodeFolderRepository extends JpaRepository<NodeFolder, Long> {
    List<NodeFolder> findByNodeBusinessIdAndIsActiveTrue(Long nodeBusinessId);
}
