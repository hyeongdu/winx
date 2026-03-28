package com.lge.winx.biz.measure.massupload.application.apply;

import com.lge.winx.biz.measure.massupload.application.dto.ApplyContext;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureTaskPotentialDto;
import com.lge.winx.biz.measure.massupload.persistence.port.MassUploadMeasureQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.common.enums.MeasureLevelCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * IL1 — Measure 그룹 적용기.
 * <p>레벨 정책상 Plan 데이터만: Task(Plan 일자) → Potential(Plan 금액 컬럼만). Measure 시트 반영은 코디네이터가 선행한다.</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MassUploadIl1MeasureGroupApplyProcessor implements MassUploadMeasureLevelGroupApplyProcessor {

    private final MassUploadMeasureQueryPort massUploadMeasureQueryPort;
    private final MassUploadTaskPlanApplyService massUploadTaskPlanApplyService;
    private final MassUploadPotentialPlanApplyService massUploadPotentialPlanApplyService;

    @Override
    public String supportedLevelCode() {
        return MeasureLevelCode.IL1.getCode();
    }

    @Override
    public void applyForExistingMeasure(Long nodeBusinessId, String mapKey, String trackingId,
                                        MeasureTaskPotentialDto dto, String updId, ApplyContext ctx,
                                        Map<String, Long> groupKeyToNodeMeasureId, NodeMeasure before) {
        NodeMeasure measure = reload(nodeBusinessId, trackingId);
        if (measure == null) {
            log.warn("[MassUpload] IL1: measure not found after update (task/potential skipped) | trackingId={}", trackingId);
            return;
        }
        applyTaskThenPotential(nodeBusinessId, mapKey, trackingId, measure, dto, ctx);
    }

    @Override
    public void applyAfterNewMeasure(Long nodeBusinessId, String mapKey, String trackingId,
                                     NodeMeasure measure, MeasureTaskPotentialDto dto, ApplyContext ctx, String updId) {
        // 코디네이터가 넘긴 엔티티가 이미 CREATE 직후 스냅샷이므로 재조회 없이 후속만
        applyTaskThenPotential(nodeBusinessId, mapKey, trackingId, measure, dto, ctx);
    }

    private NodeMeasure reload(Long nodeBusinessId, String trackingId) {
        return massUploadMeasureQueryPort.findByTrackingIdAndNodeBusinessIdRefreshed(trackingId, nodeBusinessId).orElse(null);
    }

    private void applyTaskThenPotential(Long nodeBusinessId, String mapKey, String trackingId, NodeMeasure measure,
                                       MeasureTaskPotentialDto dto, ApplyContext ctx) {
        log.debug("[MassUpload] IL1: plan task + plan potential | key={} trackingId={} taskRows={} potentialRows={}",
                mapKey, trackingId,
                dto.getTaskRows() != null ? dto.getTaskRows().size() : 0,
                dto.getPotentialRows() != null ? dto.getPotentialRows().size() : 0);
        applyPlanTaskRows(nodeBusinessId, trackingId, dto);
        applyPlanPotentialRows(trackingId, measure, dto, ctx);
    }

    private void applyPlanTaskRows(Long nodeBusinessId, String trackingId, MeasureTaskPotentialDto dto) {
        massUploadTaskPlanApplyService.applyPlanTableOnlyRows(nodeBusinessId, trackingId, dto);
    }

    private void applyPlanPotentialRows(String trackingId, NodeMeasure measure, MeasureTaskPotentialDto dto, ApplyContext ctx) {
        massUploadPotentialPlanApplyService.applyPotentialRows(trackingId, measure, dto, ctx.getAccountByNameEn());
    }
}
