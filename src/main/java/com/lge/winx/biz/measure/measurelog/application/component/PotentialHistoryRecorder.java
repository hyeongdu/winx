package com.lge.winx.biz.measure.measurelog.application.component;

import com.lge.winx.biz.measure.measurelog.application.port.PotentialHistoryLogSaveUseCase;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SavePotentialExecutionItemRequest;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PotentialHistoryRecorder {

    private final MeasureHistoryVersionResolver measureHistoryVersionResolver;
    private final PotentialHistoryLogSaveUseCase potentialHistoryLogSaveUseCase;

    public int openVersion(Long nodeMeasureId) {
        return measureHistoryVersionResolver.nextPotentialVersion(nodeMeasureId);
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
            boolean isNew,
            boolean isPotentialNew) {
        potentialHistoryLogSaveUseCase.savePotentialHistoryAndLog(
                potential, originalDetail, newDetail, measure, requesterId, now, isNew, isPotentialNew, version);
    }

    /** potential당 헤더 1건 + 연도별 detail_history 여러 건. */
    public void recordPotentialWithAllDetails(
            int version,
            MeasurePotential potentialBaseline,
            Map<Long, MeasurePotentialDetail> oldDetailsById,
            List<MeasurePotentialDetail> newDetails,
            NodeMeasure measure,
            String requesterId,
            LocalDateTime now,
            boolean isPotentialNew) {
        potentialHistoryLogSaveUseCase.savePotentialHistoryAndLogForPotential(
                potentialBaseline,
                oldDetailsById,
                newDetails,
                isPotentialNew,
                version,
                measure,
                requesterId,
                now);
    }

}
