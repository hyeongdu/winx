package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;

public interface NodeMeasureValidationUseCase {
    NodeMeasure validateCompleteness(Long nodeMeasureId, String measureLevelCode);
}
