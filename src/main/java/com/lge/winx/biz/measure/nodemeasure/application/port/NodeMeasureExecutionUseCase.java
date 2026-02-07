package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.response.ExecutionSectionResponse;

public interface NodeMeasureExecutionUseCase {
    ExecutionSectionResponse getExecution(Long id, String lang);
}
