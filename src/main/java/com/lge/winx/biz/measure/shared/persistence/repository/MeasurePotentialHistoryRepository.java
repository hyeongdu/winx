package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialHistory;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MeasurePotentialHistoryRepository extends JpaRepository<MeasurePotentialHistory, Long> {

    @Query("SELECT MAX(h.version) FROM MeasurePotentialHistory h WHERE h.measurePotentialId = :measurePotentialId")
    Optional<Integer> findMaxVersionByMeasurePotentialId(@Param("measurePotentialId") Long measurePotentialId);

    @Query("SELECT MAX(h.version) FROM MeasurePotentialHistory h WHERE h.measurePotentialId IN "
            + "(SELECT p.id FROM MeasurePotential p WHERE p.nodeMeasureId = :nodeMeasureId)")
    Optional<Integer> findMaxVersionByNodeMeasureId(@Param("nodeMeasureId") Long nodeMeasureId);
}
