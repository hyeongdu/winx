package com.lge.winx.biz.biznodes.persistence.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;

public interface NodeProjectRepository extends JpaRepository<NodeProject, Long> {
    java.util.Optional<NodeProject> findByIdAndIsActiveTrue(Long id);

    List<NodeProject> findByNodeWorkstreamIdInAndIsActiveTrue(List<Long> nodeWorkstreamIds);
    List<NodeProject> findByNodeWorkstreamIdAndIsActiveTrue(Long nodeWorkstreamId);

    boolean existsByNodeWorkstreamIdAndNameAndIsActiveTrueAndIdNot(Long nodeWorkstreamId, String name, Long id);
}
