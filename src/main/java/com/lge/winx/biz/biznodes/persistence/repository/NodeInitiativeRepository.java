package com.lge.winx.biz.biznodes.persistence.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;

public interface NodeInitiativeRepository extends JpaRepository<NodeInitiative, Long> {
    java.util.Optional<NodeInitiative> findByIdAndIsActiveTrue(Long id);

    List<NodeInitiative> findByNodeWorkstreamIdInAndIsActiveTrue(List<Long> nodeWorkstreamIds);
    List<NodeInitiative> findByNodeWorkstreamIdAndIsActiveTrue(Long nodeWorkstreamId);

    List<NodeInitiative> findByNodeProjectIdInAndIsActiveTrue(List<Long> nodeProjectIds);
    List<NodeInitiative> findByNodeProjectIdAndIsActiveTrue(Long nodeProjectId);

    List<NodeInitiative> findByNodeBusinessIdAndIsActiveTrue(Long nodeBusinessId);

    boolean existsByNodeWorkstreamIdAndNameAndIsActiveTrueAndIdNot(Long nodeWorkstreamId, String name, Long id);

    boolean existsByNodeProjectIdAndNameAndIsActiveTrueAndIdNot(Long nodeProjectId, String name, Long id);
}
