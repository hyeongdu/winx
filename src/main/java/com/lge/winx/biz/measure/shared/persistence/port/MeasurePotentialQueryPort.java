package com.lge.winx.biz.measure.shared.persistence.port;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import java.util.List;

public interface MeasurePotentialQueryPort {
    List<MeasurePotential> findActiveByNodeMeasureId(Long nodeMeasureId);
}
