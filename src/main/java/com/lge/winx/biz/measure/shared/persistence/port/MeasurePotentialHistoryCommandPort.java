package com.lge.winx.biz.measure.shared.persistence.port;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialHistory;

public interface MeasurePotentialHistoryCommandPort {
    MeasurePotentialHistory save(MeasurePotentialHistory entity);
}
