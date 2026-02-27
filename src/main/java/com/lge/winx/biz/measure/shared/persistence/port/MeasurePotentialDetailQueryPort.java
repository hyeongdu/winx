package com.lge.winx.biz.measure.shared.persistence.port;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import java.util.List;
import java.util.Optional;

public interface MeasurePotentialDetailQueryPort {
    Optional<MeasurePotentialDetail> findById(Long id);

    List<MeasurePotentialDetail> findByMeasurePotentialId(Long measurePotentialId);

    /** N+1 방지용 bulk 조회 */
    List<MeasurePotentialDetail> findByMeasurePotentialIdIn(List<Long> potentialIds);
}
