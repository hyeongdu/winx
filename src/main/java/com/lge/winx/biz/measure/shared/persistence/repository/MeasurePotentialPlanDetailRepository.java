package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlanDetail;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MeasurePotentialPlanDetailRepository extends JpaRepository<MeasurePotentialPlanDetail, Long> {
    List<MeasurePotentialPlanDetail> findByMeasurePotentialPlanId(Long measurePotentialPlanId);
}
