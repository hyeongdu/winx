package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface NodeMeasureRepositoryTmp extends JpaRepository<NodeMeasure, Long> {
    boolean existsByTrackingId(String trackingId);

    @Query("SELECT MAX(n.trackingId) FROM NodeMeasure n")
    Optional<String> findMaxTrackingId();
}
