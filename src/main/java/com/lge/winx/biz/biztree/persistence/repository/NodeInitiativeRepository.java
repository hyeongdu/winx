package com.lge.winx.biz.biztree.persistence.repository;

import com.lge.winx.biz.biztree.persistence.entity.NodeInitiative;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NodeInitiativeRepository extends JpaRepository<NodeInitiative, Long> {
    List<NodeInitiative> findByNodeWorkstreamIdInAndIsActiveTrue(List<Long> nodeWorkstreamIds);
    List<NodeInitiative> findByNodeProjectIdInAndIsActiveTrue(List<Long> nodeProjectIds);
}
