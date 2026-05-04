package com.lge.winx.biz.measure.shared.persistence.port;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import java.util.List;
import java.util.Optional;

public interface MeasurePotentialQueryPort {

    Optional<MeasurePotential> findById(Long id);

    List<MeasurePotential> findActiveByNodeMeasureId(Long nodeMeasureId);

    /** 동일 Measure 내 동일 trackingId(No)인 활성 Potential 1건 조회 */
    Optional<MeasurePotential> findActiveByNodeMeasureIdAndTrackingId(Long nodeMeasureId, Integer trackingId);

    Optional<Integer> findMaxTrackingIdByNodeMeasureId(Long nodeMeasureId);

    MeasurePotential save(MeasurePotential measurePotential);
}
