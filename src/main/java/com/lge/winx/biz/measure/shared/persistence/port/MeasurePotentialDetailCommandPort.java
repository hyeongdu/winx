package com.lge.winx.biz.measure.shared.persistence.port;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;

public interface MeasurePotentialDetailCommandPort {
    MeasurePotentialDetail save(MeasurePotentialDetail entity);
}
