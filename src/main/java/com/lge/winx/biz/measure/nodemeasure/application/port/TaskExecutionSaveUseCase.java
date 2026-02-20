package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveTaskExecutionRequest;

public interface TaskExecutionSaveUseCase {
    void saveTasks(SaveTaskExecutionRequest request);
}
