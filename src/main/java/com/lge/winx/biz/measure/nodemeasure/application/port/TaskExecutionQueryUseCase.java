package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.response.TaskExecutionItemResponse;
import java.util.List;

public interface TaskExecutionQueryUseCase {
    List<TaskExecutionItemResponse> getTasks(Long nodeMeasureId);
}
