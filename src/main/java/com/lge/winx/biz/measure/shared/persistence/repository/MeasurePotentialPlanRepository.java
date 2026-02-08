package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlan;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MeasurePotentialPlanRepository extends JpaRepository<MeasurePotentialPlan, Long> {
    List<MeasurePotentialPlan> findByNodeMeasureId(Long nodeMeasureId);

    List<MeasurePotentialPlan> findByNodeMeasureIdAndIsActiveTrue(Long nodeMeasureId);

    boolean existsByNodeMeasureId(Long nodeMeasureId);
}
