package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTaskPlan;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MeasureTaskPlanRepository extends JpaRepository<MeasureTaskPlan, Long> {
    List<MeasureTaskPlan> findByNodeMeasureId(Long nodeMeasureId);

    List<MeasureTaskPlan> findByNodeMeasureIdAndIsActiveTrue(Long nodeMeasureId);

    boolean existsByNodeMeasureId(Long nodeMeasureId);
}
