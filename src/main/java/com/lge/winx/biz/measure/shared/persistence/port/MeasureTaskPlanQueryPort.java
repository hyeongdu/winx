package com.lge.winx.biz.measure.shared.persistence.port;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTaskPlan;
import java.util.List;

public interface MeasureTaskPlanQueryPort {
    List<MeasureTaskPlan> findByNodeMeasureId(Long nodeMeasureId);

    List<MeasureTaskPlan> findActiveByNodeMeasureId(Long nodeMeasureId);
}
