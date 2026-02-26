package com.lge.winx.biz.measure.measureLog.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.SavePotentialExecutionItemRequest;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import java.time.LocalDateTime;

public interface PotentialHistoryLogSaveUseCase {
    void savePotentialHistoryAndLog(
            MeasurePotential potential,
            MeasurePotentialDetail originalDetail,
            SavePotentialExecutionItemRequest itemRequest,
            NodeMeasure measure,
            String requesterId,
            LocalDateTime now,
            boolean isNew);
}
