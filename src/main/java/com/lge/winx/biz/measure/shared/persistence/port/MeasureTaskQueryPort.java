package com.lge.winx.biz.measure.shared.persistence.port;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import java.util.List;
import java.util.Optional;

public interface MeasureTaskQueryPort {
    List<MeasureTask> findActiveByNodeMeasureId(Long nodeMeasureId);

    Optional<MeasureTask> findActiveByNodeMeasureIdAndTrackingId(Long nodeMeasureId, Integer trackingId);

    Optional<Integer> findMaxTrackingIdByNodeMeasureId(Long nodeMeasureId);
}
