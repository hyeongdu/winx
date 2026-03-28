package com.lge.winx.biz.measure.massupload.application.apply;

import com.lge.winx.biz.measure.measurelog.application.port.MeasureUnifiedLogUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureHistoryChangeCommand;
import com.lge.winx.biz.measure.nodemeasure.application.mapper.NodeMeasureHistoryChangeCommandMapper;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureHistoryCommandPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * Mass Upload IL2 — 기존 Measure 1건의 이력 기록기.
 * <p>sync 전 스냅샷({@code before})과 최종 상태({@code after})를 비교해 변경점이 있는 항목만 순서대로 기록한다.</p>
 * <ol>
 *   <li>UPDATE_STAFFING — measure_owner 변경 시. measure_log 미적재.</li>
 *   <li>UPDATE_INFO — description/frequency/customized/assumption 중 1개라도 변경 시.
 *       measure_log 적재(version max+1).</li>
 * </ol>
 * <p>MOVE_NODE는 {@link com.lge.winx.biz.measure.massupload.application.MassUploadApplyService#prepareTreeAndMeasures}
 * 단계에서 IL0/IL1/IL2 모든 레벨에 대해 이미 기록된다.
 * {@code before} 스냅샷은 prepareTreeAndMeasures 실행 이후 캡처되므로 initiative 이동이 반영된 상태이며,
 * 이 recorder에서는 MOVE_NODE를 감지할 수 없다.</p>
 * <p>CHANGE_STATUS는 {@link MassUploadApplyMeasureStatusApplier#applySheetMeasureStatusThenEnforceByLevel}
 * 에서 sync 단계에 이미 기록되므로 여기서는 생략한다.</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MassUploadIl2ExistingMeasureHistoryRecorder {

    private final NodeMeasureHistoryCommandPort nodeMeasureHistoryCommandPort;
    private final MeasureUnifiedLogUseCase measureUnifiedLogUseCase;

    public void record(NodeMeasure before, NodeMeasure after, String requesterId) {
        // 1. UPDATE_STAFFING
        if (!Objects.equals(before.getMeasureOwnerId(), after.getMeasureOwnerId())) {
            NodeMeasureHistoryChangeCommand cmd = NodeMeasureHistoryChangeCommandMapper.fromMassUploadUpdateStaffing(after, before);
            nodeMeasureHistoryCommandPort.saveChangeRecord(cmd, requesterId);
            log.debug("[MassUpload] IL2: UPDATE_STAFFING recorded | measureId={}", after.getId());
        }

        // 3. UPDATE_INFO
        NodeMeasureHistoryChangeCommand infoCmd = NodeMeasureHistoryChangeCommandMapper.fromMassUploadUpdateInfo(after, before);
        boolean anyInfoChanged = Boolean.TRUE.equals(infoCmd.getIsChangedDescription())
                || Boolean.TRUE.equals(infoCmd.getIsChangedMeasureFrequencyCode())
                || Boolean.TRUE.equals(infoCmd.getIsChangedMeasureCustomizedCode())
                || Boolean.TRUE.equals(infoCmd.getIsChangedAssumptionOfMeasure());
        if (anyInfoChanged) {
            measureUnifiedLogUseCase.updateMeasureInfoLogWithVersion(after.getId(), infoCmd, requesterId);
            log.debug("[MassUpload] IL2: UPDATE_INFO recorded (with version) | measureId={}", after.getId());
        }

        // 2. CHANGE_STATUS — MassUploadApplyMeasureStatusApplier.applySheetMeasureStatusThenEnforceByLevel 에서 이미 기록
        // 3. MOVE_NODE — MassUploadApplyService.prepareTreeAndMeasures 에서 이미 기록 (before 캡처 시점 이전)
    }
}
