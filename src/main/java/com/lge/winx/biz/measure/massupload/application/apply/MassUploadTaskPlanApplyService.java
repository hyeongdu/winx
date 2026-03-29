package com.lge.winx.biz.measure.massupload.application.apply;

import com.lge.winx.biz.measure.massupload.application.dto.MeasureTaskPotentialDto;
import com.lge.winx.biz.measure.massupload.application.dto.TaskUploadRowDto;
import com.lge.winx.biz.measure.massupload.persistence.port.MassUploadMeasureQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Mass Upload — Task 시트 Plan 열 반영.
 * <p>IL1: {@link #applyPlanTableOnlyRows} — {@code measure_task_plan}만 저장.</p>
 * <p>IL2 plan 단계: {@link #applyTaskRows} — {@code measure_task}(plan 컬럼) + history 포함.</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MassUploadTaskPlanApplyService {

    private final MassUploadMeasureQueryPort massUploadMeasureQueryPort;
    private final MassUploadMeasureTaskSaveService massUploadMeasureTaskSaveService;

    /**
     * IL1 전용 — {@code measure_task_plan}만 저장, {@code measure_task} 및 history 없음.
     */
    public void applyPlanTableOnlyRows(Long nodeBusinessId, String trackingId, MeasureTaskPotentialDto dto) {
        if (dto.getTaskRows() == null || dto.getTaskRows().isEmpty()) {
            return;
        }
        Optional<NodeMeasure> measureOpt = massUploadMeasureQueryPort.findByTrackingIdAndNodeBusinessIdRefreshed(trackingId, nodeBusinessId);
        if (measureOpt.isEmpty()) {
            return;
        }
        Long nodeMeasureId = measureOpt.get().getId();

        List<MassUploadTaskSheetParsedRow> parsed = new ArrayList<>();
        for (TaskUploadRowDto row : dto.getTaskRows()) {
            MassUploadTaskApplyShared.parseIl1Row(row).ifPresent(parsed::add);
        }
        if (parsed.isEmpty()) {
            return;
        }
        log.debug("[MassUpload] applying plan-only task rows (IL1) | trackingId={} nodeMeasureId={} count={}", trackingId, nodeMeasureId, parsed.size());
        massUploadMeasureTaskSaveService.savePlanTableOnly(nodeMeasureId, parsed);
        log.debug("[MassUpload] plan-only task rows applied (IL1) trackingId={}", trackingId);
    }

    /**
     * IL2 plan 단계 — {@code measure_task}(plan 컬럼) + {@code measure_task_plan} 저장.
     * <p>이력 기록은 하지 않는다 — impl 단계에서 plan 이전 스냅샷을 기준으로 한 번만 기록한다.</p>
     *
     * @return plan 적용 전 스냅샷 (impl 단계에서 이력 기준으로 사용). task 행이 없으면 빈 맵.
     */
    public Map<Integer, MeasureTask> applyTaskRows(Long nodeBusinessId, String trackingId, MeasureTaskPotentialDto dto) {
        if (dto.getTaskRows() == null || dto.getTaskRows().isEmpty()) {
            return Map.of();
        }
        Optional<NodeMeasure> measureOpt = massUploadMeasureQueryPort.findByTrackingIdAndNodeBusinessIdRefreshed(trackingId, nodeBusinessId);
        if (measureOpt.isEmpty()) {
            return Map.of();
        }
        Long nodeMeasureId = measureOpt.get().getId();

        List<MassUploadTaskSheetParsedRow> parsed = new ArrayList<>();
        for (TaskUploadRowDto row : dto.getTaskRows()) {
            MassUploadTaskApplyShared.parseIl1Row(row).ifPresent(parsed::add);
        }
        if (parsed.isEmpty()) {
            return Map.of();
        }
        log.debug("[MassUpload] applying plan task rows (IL2 plan step) | trackingId={} nodeMeasureId={} count={}", trackingId, nodeMeasureId, parsed.size());
        Map<Integer, MeasureTask> prePlanSnapshot = massUploadMeasureTaskSaveService.savePlanColumnsTasks(nodeMeasureId, parsed);
        log.debug("[MassUpload] plan task rows applied (IL2 plan step) trackingId={}", trackingId);
        return prePlanSnapshot;
    }
}
