package com.lge.winx.biz.measure.shared.persistence.port;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetailHistory;
import java.util.List;

public interface MeasurePotentialDetailHistoryQueryPort {

    List<MeasurePotentialDetailHistory> findByMeasurePotentialHistoryIdIn(List<Long> measurePotentialHistoryIds);

}
