package com.lge.winx.biz.measure.shared.persistence.port;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlanDetail;
import java.util.List;
import java.util.Optional;

public interface MeasurePotentialPlanDetailQueryPort {
    List<MeasurePotentialPlanDetail> findByMeasurePotentialPlanId(Long measurePotentialPlanId);

    /** N+1 방지용 bulk 조회 */
    List<MeasurePotentialPlanDetail> findByMeasurePotentialPlanIdIn(List<Long> planIds);

    Optional<MeasurePotentialPlanDetail> findById(Long id);
}
