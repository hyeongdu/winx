package com.lge.winx.biz.measure.measureLog.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveTaskExecutionItemRequest;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import java.time.LocalDateTime;

public interface TaskHistoryLogSaveUseCase {
    void saveTaskHistoryAndLog(MeasureTask task, SaveTaskExecutionItemRequest item, NodeMeasure measure,
            Integer diffEndDay, String requesterId, LocalDateTime now);
}
