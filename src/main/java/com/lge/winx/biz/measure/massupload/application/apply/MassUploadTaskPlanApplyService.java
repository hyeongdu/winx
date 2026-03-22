package com.lge.winx.biz.measure.massupload.application.apply;

import com.lge.winx.biz.measure.massupload.application.dto.MeasureTaskPotentialDto;
import com.lge.winx.biz.measure.massupload.application.dto.TaskUploadRowDto;
import com.lge.winx.biz.measure.massupload.persistence.port.MassUploadMeasureQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Mass Upload — Task 시트 Plan 열만 반영. IL1 전용 호출 또는 IL2에서 Implementation Task 전 단계.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MassUploadTaskPlanApplyService {

    private final MassUploadMeasureQueryPort massUploadMeasureQueryPort;
    private final MassUploadMeasureTaskSaveService massUploadMeasureTaskSaveService;

    public void applyTaskRows(Long nodeBusinessId, String trackingId, MeasureTaskPotentialDto dto) {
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
        log.debug("[MassUpload] applying Plan task rows | trackingId={} nodeMeasureId={} count={}", trackingId, nodeMeasureId, parsed.size());
        massUploadMeasureTaskSaveService.savePlanColumnsTasks(nodeMeasureId, parsed);
        log.debug("[MassUpload] Plan task rows applied trackingId={}", trackingId);
    }
}
