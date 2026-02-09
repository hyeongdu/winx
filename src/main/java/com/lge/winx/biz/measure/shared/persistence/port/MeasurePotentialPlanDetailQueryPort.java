package com.lge.winx.biz.measure.shared.persistence.port;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlanDetail;
import java.util.List;
import java.util.Optional;

public interface MeasurePotentialPlanDetailQueryPort {
    List<MeasurePotentialPlanDetail> findByMeasurePotentialPlanId(Long measurePotentialPlanId);

    Optional<MeasurePotentialPlanDetail> findById(Long id);
}
