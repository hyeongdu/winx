package com.lge.winx.biz.biznodes.persistence.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;

public interface NodeInitiativeRepository extends JpaRepository<NodeInitiative, Long> {
    List<NodeInitiative> findByNodeWorkstreamIdInAndIsActiveTrue(List<Long> nodeWorkstreamIds);

    List<NodeInitiative> findByNodeProjectIdInAndIsActiveTrue(List<Long> nodeProjectIds);
}
