package com.lge.winx.biz.measure.shared.persistence.port;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;

public interface MeasurePotentialCommandPort {
    MeasurePotential save(MeasurePotential entity);
}
