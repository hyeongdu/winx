package com.lge.winx.biz.measure.measurelog.application.port;

import com.lge.winx.biz.measure.measurelog.application.dto.SaveTaskHistoryRequest;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import java.time.LocalDateTime;

public interface TaskHistoryLogSaveUseCase {
        void saveTaskHistoryAndLog(MeasureTask task, SaveTaskHistoryRequest request, NodeMeasure measure,
                        Integer diffEndDay, String requesterId, LocalDateTime now);

        void saveTaskHistoryAndLog(MeasureTask task, SaveTaskHistoryRequest request, NodeMeasure measure,
                        Integer diffEndDay, String requesterId, LocalDateTime now, Integer fixedVersion);
}
