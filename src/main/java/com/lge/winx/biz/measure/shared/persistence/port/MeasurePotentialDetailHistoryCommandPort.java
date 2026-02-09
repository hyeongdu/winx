package com.lge.winx.biz.measure.shared.persistence.port;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetailHistory;

public interface MeasurePotentialDetailHistoryCommandPort {
    void save(MeasurePotentialDetailHistory entity);
}
