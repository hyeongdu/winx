package com.lge.winx.biz.measure.shared.persistence.port;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import java.util.List;

public interface MeasurePotentialDetailQueryPort {
    List<MeasurePotentialDetail> findByMeasurePotentialId(Long measurePotentialId);
}
