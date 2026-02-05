package com.lge.winx.biz.measure.shared.persistence.port;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlanDetail;
import java.util.List;

public interface MeasurePotentialPlanDetailQueryPort {
    List<MeasurePotentialPlanDetail> findByMeasurePotentialPlanId(Long measurePotentialPlanId);
}
