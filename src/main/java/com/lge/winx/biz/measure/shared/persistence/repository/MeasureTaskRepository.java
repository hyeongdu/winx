package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MeasureTaskRepository extends JpaRepository<MeasureTask, Long> {
    List<MeasureTask> findByNodeMeasureIdAndIsActiveTrue(Long nodeMeasureId);

    MeasureTask findByNodeMeasureIdAndTrackingIdAndIsActiveTrue(Long nodeMeasureId, Integer trackingId);

    @Query("SELECT MAX(t.trackingId) FROM MeasureTask t WHERE t.nodeMeasureId = :nodeMeasureId")
    Optional<Integer> findMaxTrackingIdByNodeMeasureId(@Param("nodeMeasureId") Long nodeMeasureId);
}
