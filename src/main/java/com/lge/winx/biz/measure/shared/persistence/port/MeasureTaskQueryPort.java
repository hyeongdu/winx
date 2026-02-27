package com.lge.winx.biz.measure.shared.persistence.port;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import java.util.List;

public interface MeasureTaskQueryPort {
    List<MeasureTask> findActiveByNodeMeasureId(Long nodeMeasureId);

    java.util.Optional<MeasureTask> findActiveByNodeMeasureIdAndTrackingId(Long nodeMeasureId, Integer trackingId);
}
