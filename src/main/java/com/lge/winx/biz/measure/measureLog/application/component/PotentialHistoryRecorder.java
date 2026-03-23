package com.lge.winx.biz.measure.measureLog.application.component;

import com.lge.winx.biz.measure.measureLog.application.port.PotentialHistoryLogSaveUseCase;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SavePotentialExecutionItemRequest;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PotentialHistoryRecorder {

    private final MeasurePotentialHistoryVersionResolver measurePotentialHistoryVersionResolver;
    private final PotentialHistoryLogSaveUseCase potentialHistoryLogSaveUseCase;

    public int openVersion(Long nodeMeasureId) {
        return measurePotentialHistoryVersionResolver.nextVersionForMeasure(nodeMeasureId);
    }

    public void recordFromRequest(
            int version,
            MeasurePotential potential,
            MeasurePotentialDetail originalDetail,
            SavePotentialExecutionItemRequest itemRequest,
            NodeMeasure measure,
            String requesterId,
            LocalDateTime now,
            boolean isNew) {
        potentialHistoryLogSaveUseCase.savePotentialHistoryAndLog(
                potential, originalDetail, itemRequest, measure, requesterId, now, isNew, version);
    }

    public void recordFromDetail(
            int version,
            MeasurePotential potential,
            MeasurePotentialDetail originalDetail,
            MeasurePotentialDetail newDetail,
            NodeMeasure measure,
            String requesterId,
            LocalDateTime now,
            boolean isNew) {
        potentialHistoryLogSaveUseCase.savePotentialHistoryAndLog(
                potential, originalDetail, newDetail, measure, requesterId, now, isNew, version);
    }

    public void recordDeletion(
            int version,
            MeasurePotential potential,
            List<MeasurePotentialDetail> lastDetails,
            NodeMeasure measure,
            String requesterId,
            LocalDateTime now) {
        potentialHistoryLogSaveUseCase.savePotentialDeletionHistoryAndLog(
                potential, lastDetails, measure, requesterId, now, version);
    }
}
