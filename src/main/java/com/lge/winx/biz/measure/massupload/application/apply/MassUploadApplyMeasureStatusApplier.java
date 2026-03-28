package com.lge.winx.biz.measure.massupload.application.apply;

import com.lge.winx.biz.measure.massupload.application.constants.MassUploadHeader;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureUploadRowDto;
import com.lge.winx.biz.measure.measurelog.application.port.MeasureUnifiedLogUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureStatusPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 시트 Status 컬럼 반영 및 Measure status를 레벨 규칙에 맞게 보정 (IL0 → Ready, IL4 미만 Completed → START 등).
 */
@Component
@RequiredArgsConstructor
public class MassUploadApplyMeasureStatusApplier {

    private static final String STATUS_NOT_STARTED = "Not Started";

    private final MeasureStatusPort measureStatusPort;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final MeasureUnifiedLogUseCase measureUnifiedLogUseCase;

    /**
     * 시트의 Status 셀을 DB {@code measure_status_code}에 반영한 뒤, 레벨 규칙으로 한 번 더 보정한다.
     * <p>검증을 통과한 행만 적용되므로, IL1/IL2의 Started·Dropped·IL0의 Not Started 등이 여기서 반영된다.</p>
     * <p>CHANGE_STATUS 이력은 before/after 비교 후 실제 변경이 있을 때만 기록한다(기존 Measure 경로 전용).</p>
     */
    public void applySheetMeasureStatusThenEnforceByLevel(Long nodeMeasureId, MeasureUploadRowDto row) {
        if (nodeMeasureId == null) {
            return;
        }
        NodeMeasure before = nodeMeasureQueryPort.findById(nodeMeasureId).orElse(null);
        String statusBefore = before != null ? before.getMeasureStatusCode() : null;

        applyMeasureStatusFromSheetRow(nodeMeasureId, row);
        NodeMeasure fresh = nodeMeasureQueryPort.findById(nodeMeasureId).orElse(null);
        enforceMeasureStatusByLevel(fresh);

        NodeMeasure after = nodeMeasureQueryPort.findById(nodeMeasureId).orElse(null);
        String statusAfter = after != null ? after.getMeasureStatusCode() : null;
        if (statusAfter != null && !statusAfter.equals(statusBefore)) {
            measureUnifiedLogUseCase.changeMeasureStatusLog(nodeMeasureId);
        }
    }

    /**
     * 신규 Measure(IL1/IL2) 전용 — 시트 Status 반영 + 레벨 보정 후 <b>항상</b> CHANGE_STATUS 이력을 기록한다.
     * <p>일반 레벨업 경로({@link com.lge.winx.biz.measure.nodemeasure.application.MeasureLevelUpRequestService})가
     * IL0→IL1 시 무조건 상태 변경 이력을 남기는 것과 동일한 정책.</p>
     */
    public void applySheetMeasureStatusThenEnforceByLevelForNewMeasure(Long nodeMeasureId, MeasureUploadRowDto row) {
        if (nodeMeasureId == null) {
            return;
        }
        applyMeasureStatusFromSheetRow(nodeMeasureId, row);
        NodeMeasure fresh = nodeMeasureQueryPort.findById(nodeMeasureId).orElse(null);
        enforceMeasureStatusByLevel(fresh);
        measureUnifiedLogUseCase.changeMeasureStatusLog(nodeMeasureId);
    }

    /**
     * 시트 Status → 코드 매핑 후 업데이트. 빈 셀이면 DB 유지.
     */
    private void applyMeasureStatusFromSheetRow(Long nodeMeasureId, MeasureUploadRowDto row) {
        if (row == null) {
            return;
        }
        String statusCell = MassUploadApplyCellSupport.cell(row, MassUploadHeader.MEASURE_STATUS);
        if (statusCell == null || statusCell.isBlank()) {
            return;
        }
        String trimmed = statusCell.trim();
        String code = resolveStatusCodeFromSheetLabel(trimmed);
        if (code != null) {
            measureStatusPort.updateMeasureStatusCode(nodeMeasureId, code);
        }
    }

    private static String resolveStatusCodeFromSheetLabel(String trimmed) {
        if (trimmed.equalsIgnoreCase(STATUS_NOT_STARTED)
                || trimmed.equalsIgnoreCase(ComMeasureStatusCode.Ready.getName())) {
            return ComMeasureStatusCode.Ready.getCode();
        }
        if (trimmed.equalsIgnoreCase(ComMeasureStatusCode.START.getName())) {
            return ComMeasureStatusCode.START.getCode();
        }
        if (trimmed.equalsIgnoreCase(ComMeasureStatusCode.DROP.getName())) {
            return ComMeasureStatusCode.DROP.getCode();
        }
        if (trimmed.equalsIgnoreCase(ComMeasureStatusCode.COMPLETED.getName())) {
            return ComMeasureStatusCode.COMPLETED.getCode();
        }
        return null;
    }

    /**
     * <ul>
     *   <li>IL0: Not Started(Ready)만 허용.</li>
     *   <li>IL4가 아니면 Completed는 허용하지 않고 START로 되돌림.</li>
     * </ul>
     */
    public void enforceMeasureStatusByLevel(NodeMeasure measure) {
        if (measure == null) {
            return;
        }
        String levelCode = measure.getMeasureLevelCode();
        String statusCode = measure.getMeasureStatusCode();

        if (MeasureLevelCode.IL0.getCode().equals(levelCode)) {
            if (!ComMeasureStatusCode.Ready.getCode().equals(statusCode)) {
                measureStatusPort.updateMeasureStatusCode(measure.getId(), ComMeasureStatusCode.Ready.getCode());
            }
            return;
        }
        if (!MeasureLevelCode.IL4.getCode().equals(levelCode) && ComMeasureStatusCode.COMPLETED.getCode().equals(statusCode)) {
            measureStatusPort.updateMeasureStatusCode(measure.getId(), ComMeasureStatusCode.START.getCode());
        }
    }
}
