package com.lge.winx.biz.biznodes.persistence.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

import com.lge.winx.biz.biznodes.persistence.entity.NodeFolder;

public interface NodeFolderRepository extends JpaRepository<NodeFolder, Long> {
    List<NodeFolder> findByNodeBusinessIdAndIsActiveTrue(Long nodeBusinessId);
}
