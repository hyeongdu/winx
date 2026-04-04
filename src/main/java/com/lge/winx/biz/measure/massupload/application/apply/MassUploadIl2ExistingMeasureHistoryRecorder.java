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
 * <p>MOVE_NODE(노드 트리 이동)는 Mass Upload 기등록 Measure에 대해 수행하지 않는다(검증에서 시트 경로·DB initiative 불일치 시 차단).
 * 따라서 이 recorder의 {@code before}/{@code after} 비교 범위에서 initiative 이동은 발생하지 않는다.</p>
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
        // MOVE_NODE — Mass Upload 기등록 경로에서는 미수행
    }
}
