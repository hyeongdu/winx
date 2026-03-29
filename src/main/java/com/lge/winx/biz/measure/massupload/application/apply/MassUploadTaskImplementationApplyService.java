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
 * Mass Upload — Task 시트 IL2 후반: Act/FC 열만 {@code start_date}/{@code end_date} 에 반영.
 * Plan 일자는 {@link MassUploadTaskPlanApplyService} 선행 단계에서 처리한다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MassUploadTaskImplementationApplyService {

    private final MassUploadMeasureQueryPort massUploadMeasureQueryPort;
    private final MassUploadMeasureTaskSaveService massUploadMeasureTaskSaveService;

    /**
     * @param prePlanSnapshot plan 단계 이전 스냅샷 ({@link MassUploadTaskPlanApplyService#applyTaskRows} 반환값).
     *                        이 스냅샷을 기준으로 plan·impl 전체 변경 이력을 한 번만 기록한다.
     */
    public void applyTaskRows(Long nodeBusinessId, String trackingId, MeasureTaskPotentialDto dto,
                              Map<Integer, MeasureTask> prePlanSnapshot) {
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
            MassUploadTaskApplyShared.parseIl2Row(row).ifPresent(parsed::add);
        }
        if (parsed.isEmpty()) {
            return;
        }
        log.debug("[MassUpload] applying Implementation task rows | trackingId={} nodeMeasureId={} count={}", trackingId, nodeMeasureId, parsed.size());
        massUploadMeasureTaskSaveService.saveImplementationColumnsTasks(nodeMeasureId, parsed, prePlanSnapshot);
        log.debug("[MassUpload] Implementation tasks applied trackingId={}", trackingId);
    }
}
