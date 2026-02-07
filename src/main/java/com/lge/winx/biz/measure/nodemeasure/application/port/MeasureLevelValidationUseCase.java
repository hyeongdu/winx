package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.common.enums.MeasureLevelCode;

public interface MeasureLevelValidationUseCase {
    com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure validate(Long businessId,
                                                                          Long nodeMeasureId,
                                                                          MeasureLevelCode targetLevel);
}
