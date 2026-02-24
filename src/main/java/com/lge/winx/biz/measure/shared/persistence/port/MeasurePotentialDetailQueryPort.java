package com.lge.winx.biz.measure.shared.persistence.port;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import java.util.Optional;
import java.util.List;

public interface MeasurePotentialDetailQueryPort {
    Optional<MeasurePotentialDetail> findById(Long id);

    List<MeasurePotentialDetail> findByMeasurePotentialId(Long measurePotentialId);
}
