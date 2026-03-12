package com.lge.winx.biz.measure.measureLog.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveNodeMeasureIl2Request;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;

public interface MeasureHistoryLogSaveUseCase {
    void saveMeasureHistory(NodeMeasure measure, SaveNodeMeasureIl2Request request, String requesterId);

    void saveMeasureHistory(NodeMeasure measure, String currency, String requesterId);

    void saveSubmissionLog(NodeMeasure measure, Long submissionId, String requesterId);
}
