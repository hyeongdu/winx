package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MeasurePotentialRepository extends JpaRepository<MeasurePotential, Long> {
    List<MeasurePotential> findByNodeMeasureIdAndIsActiveTrue(Long nodeMeasureId);

    Optional<MeasurePotential> findByNodeMeasureIdAndTrackingIdAndIsActiveTrue(
            @Param("nodeMeasureId") Long nodeMeasureId, @Param("trackingId") Integer trackingId);

    @Query("SELECT MAX(p.trackingId) FROM MeasurePotential p WHERE p.nodeMeasureId = :nodeMeasureId")
    Optional<Integer> findMaxTrackingIdByNodeMeasureId(@Param("nodeMeasureId") Long nodeMeasureId);
}
