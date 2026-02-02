package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.CreateNodeMeasureRequest;

public interface NodeMeasureCommandUseCase {
    Long create(CreateNodeMeasureRequest request);
}
