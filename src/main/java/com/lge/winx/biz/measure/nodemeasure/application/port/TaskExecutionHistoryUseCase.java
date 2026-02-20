package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.response.TaskHistoryItemResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface TaskExecutionHistoryUseCase {
    Page<TaskHistoryItemResponse> getTaskHistory(Long nodeMeasureId, Pageable pageable);
}
