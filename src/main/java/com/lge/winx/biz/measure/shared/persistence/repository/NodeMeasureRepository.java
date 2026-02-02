package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NodeMeasureRepository extends JpaRepository<NodeMeasure, Long> {
    boolean existsByTrackingId(String trackingId);

    List<NodeMeasure> findByNodeInitiativeIdInAndIsActiveTrue(List<Long> nodeInitiativeIds);

    boolean existsByNodeBusinessIdAndName(Long nodeBusinessId, String name);
}
