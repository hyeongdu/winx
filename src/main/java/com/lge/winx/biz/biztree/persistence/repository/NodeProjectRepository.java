package com.lge.winx.biz.biztree.persistence.repository;

import com.lge.winx.biz.biztree.persistence.entity.NodeProject;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NodeProjectRepository extends JpaRepository<NodeProject, Long> {
    List<NodeProject> findByNodeWorkstreamIdInAndIsActiveTrue(List<Long> nodeWorkstreamIds);
}
