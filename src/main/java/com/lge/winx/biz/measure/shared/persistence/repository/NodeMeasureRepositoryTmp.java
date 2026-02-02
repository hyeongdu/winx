package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NodeMeasureRepositoryTmp extends JpaRepository<NodeMeasure, Long> {
    boolean existsByTrackingId(String trackingId);
}
