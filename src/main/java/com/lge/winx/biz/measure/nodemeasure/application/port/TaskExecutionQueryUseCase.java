package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.response.TaskExecutionSectionResponse;

public interface TaskExecutionQueryUseCase {
    TaskExecutionSectionResponse getTasks(Long nodeMeasureId);
}
