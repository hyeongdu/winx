package com.lge.winx.biz.measure.shared.persistence.port;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import java.util.List;
import java.util.Optional;

public interface MeasurePotentialQueryPort {
    List<MeasurePotential> findActiveByNodeMeasureId(Long nodeMeasureId);

    Optional<Integer> findMaxTrackingIdByNodeMeasureId(Long nodeMeasureId);

    MeasurePotential save(MeasurePotential measurePotential);
}
