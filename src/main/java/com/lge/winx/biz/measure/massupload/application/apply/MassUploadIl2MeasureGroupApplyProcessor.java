package com.lge.winx.biz.measure.massupload.application.apply;

import com.lge.winx.biz.measure.massupload.application.dto.ApplyContext;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureTaskPotentialDto;
import com.lge.winx.biz.measure.massupload.persistence.port.MassUploadMeasureQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.common.enums.MeasureLevelCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * IL2 — Measure 그룹 적용기.
 * <p>Measure 시트 반영은 코디네이터가 선행. 순서: Plan Task → Implementation Task → Plan Potential → Implementation Potential.</p>
 * <p>기존 Measure({@link #applyForExistingMeasure})에서는 모든 시트 반영 완료 후
 * {@link MassUploadIl2ExistingMeasureHistoryRecorder}로 변경 이력을 기록한다.</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MassUploadIl2MeasureGroupApplyProcessor implements MassUploadMeasureLevelGroupApplyProcessor {

    private final MassUploadMeasureQueryPort massUploadMeasureQueryPort;
    private final MassUploadTaskPlanApplyService massUploadTaskPlanApplyService;
    private final MassUploadTaskImplementationApplyService massUploadTaskImplementationApplyService;
    private final MassUploadPotentialPlanApplyService massUploadPotentialPlanApplyService;
    private final MassUploadPotentialImplementationApplyService massUploadPotentialImplementationApplyService;
    private final MassUploadIl2ExistingMeasureHistoryRecorder il2ExistingMeasureHistoryRecorder;

    @Override
    public String supportedLevelCode() {
        return MeasureLevelCode.IL2.getCode();
    }

    @Override
    public void applyForExistingMeasure(Long nodeBusinessId, String mapKey, String trackingId,
                                        MeasureTaskPotentialDto dto, String updId, ApplyContext ctx,
                                        Map<String, Long> groupKeyToNodeMeasureId, NodeMeasure before) {
        NodeMeasure measure = reload(nodeBusinessId, trackingId);
        if (measure == null) {
            log.warn("[MassUpload] IL2: measure not found after update (task/potential skipped) | trackingId={}", trackingId);
            return;
        }
        applyTaskThenPotential(nodeBusinessId, mapKey, trackingId, measure, dto, ctx, updId, before);
    }

    @Override
    public void applyAfterNewMeasure(Long nodeBusinessId, String mapKey, String trackingId,
                                     NodeMeasure measure, MeasureTaskPotentialDto dto, ApplyContext ctx, String updId) {
        // 코디네이터가 CREATE 직후 조회한 measure 그대로 사용 — 신규는 이력 비교 대상 없음
        applyTaskThenPotential(nodeBusinessId, mapKey, trackingId, measure, dto, ctx, updId, null);
    }

    private NodeMeasure reload(Long nodeBusinessId, String trackingId) {
        return massUploadMeasureQueryPort.findByTrackingIdAndNodeBusinessIdRefreshed(trackingId, nodeBusinessId).orElse(null);
    }

    private void applyTaskThenPotential(Long nodeBusinessId, String mapKey, String trackingId, NodeMeasure measure,
                                       MeasureTaskPotentialDto dto, ApplyContext ctx, String updId, NodeMeasure before) {
        log.info("[MassUpload][DIAG] IL2 applyTaskThenPotential start | key={} trackingId={} taskRows={} potentialRows={}",
                mapKey, trackingId,
                dto.getTaskRows() != null ? dto.getTaskRows().size() : 0,
                dto.getPotentialRows() != null ? dto.getPotentialRows().size() : 0);
        Map<Integer, MeasureTask> prePlanSnapshot = applyPlanTaskRows(nodeBusinessId, trackingId, dto);
        log.info("[MassUpload][DIAG] IL2 plan task done | key={}", mapKey);
        applyImplementationTaskRows(nodeBusinessId, trackingId, dto, prePlanSnapshot);
        log.info("[MassUpload][DIAG] IL2 impl task done | key={}", mapKey);
        applyPlanPotentialRows(trackingId, measure, dto, ctx);
        log.info("[MassUpload][DIAG] IL2 plan potential done | key={}", mapKey);
        applyImplementationPotentialRows(trackingId, measure, dto, ctx);
        log.info("[MassUpload][DIAG] IL2 impl potential done | key={}", mapKey);

        if (before != null) {
            NodeMeasure after = reload(nodeBusinessId, trackingId);
            if (after != null) {
                il2ExistingMeasureHistoryRecorder.record(before, after, updId);
            }
        }
    }

    private Map<Integer, MeasureTask> applyPlanTaskRows(Long nodeBusinessId, String trackingId, MeasureTaskPotentialDto dto) {
        return massUploadTaskPlanApplyService.applyTaskRows(nodeBusinessId, trackingId, dto);
    }

    private void applyImplementationTaskRows(Long nodeBusinessId, String trackingId, MeasureTaskPotentialDto dto,
                                             Map<Integer, MeasureTask> prePlanSnapshot) {
        massUploadTaskImplementationApplyService.applyTaskRows(nodeBusinessId, trackingId, dto, prePlanSnapshot);
    }

    private void applyPlanPotentialRows(String trackingId, NodeMeasure measure, MeasureTaskPotentialDto dto, ApplyContext ctx) {
        massUploadPotentialPlanApplyService.applyPotentialRows(trackingId, measure, dto, ctx.getAccountByNameEn());
    }

    private void applyImplementationPotentialRows(String trackingId, NodeMeasure measure, MeasureTaskPotentialDto dto,
                                                  ApplyContext ctx) {
        massUploadPotentialImplementationApplyService.applyPotentialRows(trackingId, measure, dto, ctx.getAccountByNameEn());
    }
}
