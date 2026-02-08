package com.lge.winx.biz.measure.shared.persistence.port;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlan;
import java.util.List;

public interface MeasurePotentialPlanQueryPort {
    List<MeasurePotentialPlan> findByNodeMeasureId(Long nodeMeasureId);

    List<MeasurePotentialPlan> findActiveByNodeMeasureId(Long nodeMeasureId);
}
