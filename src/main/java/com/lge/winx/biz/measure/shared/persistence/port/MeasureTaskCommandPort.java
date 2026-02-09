package com.lge.winx.biz.measure.shared.persistence.port;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;

public interface MeasureTaskCommandPort {
    MeasureTask save(MeasureTask entity);
}
