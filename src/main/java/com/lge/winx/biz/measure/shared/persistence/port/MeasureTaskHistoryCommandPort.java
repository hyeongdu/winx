package com.lge.winx.biz.measure.shared.persistence.port;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTaskHistory;

public interface MeasureTaskHistoryCommandPort {
    MeasureTaskHistory save(MeasureTaskHistory entity);
}
