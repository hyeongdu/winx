package com.lge.winx.biz.measure.approval.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface NodeMeasureJpaRepository extends JpaRepository<NodeMeasure, Long> {

    Optional<NodeMeasure> findFirstByNodeInitiativeIdOrderByIdAsc(Long nodeInitiativeId);
}
