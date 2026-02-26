package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MeasureTaskRepository extends JpaRepository<MeasureTask, Long> {
    List<MeasureTask> findByNodeMeasureIdAndIsActiveTrue(Long nodeMeasureId);

    MeasureTask findByNodeMeasureIdAndTrackingIdAndIsActiveTrue(Long nodeMeasureId, Integer trackingId);
}
