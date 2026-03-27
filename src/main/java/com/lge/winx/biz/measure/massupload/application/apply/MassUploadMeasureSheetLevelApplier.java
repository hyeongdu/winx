package com.lge.winx.biz.measure.massupload.application.apply;

import com.lge.winx.biz.measure.massupload.application.constants.MassUploadHeader;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureUploadRowDto;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureLevelChangeHistoryUseCase;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureLevelUpPort;
import com.lge.winx.common.enums.MeasureLevelCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 시트 Implementation Level(IL0~IL2)을 DB {@code measure_level_code}에 반영.
 * <p>노드 {@code create()}는 항상 IL0로만 생성되므로, 시트 값과 일치시키기 위해 신규 행에서 항상 호출한다(IL0 포함).</p>
 * <p>IL1/IL2 신규 생성 시 레벨 변경 이력(node_measure_history CHANGE_LEVEL)도 함께 기록한다.</p>
 */
@Component
@RequiredArgsConstructor
public class MassUploadMeasureSheetLevelApplier {

    private final MeasureLevelUpPort measureLevelUpPort;
    private final MeasureLevelChangeHistoryUseCase measureLevelChangeHistoryUseCase;

    /**
     * 검증에서 IL0~IL2만 통과하므로, 파싱 결과를 그대로 반영한다. IL3/IL4는 검증 단계에서 제외된다.
     * IL1/IL2인 경우 레벨 변경 이력을 추가로 기록한다(신규 생성 전용 경로에서만 호출됨).
     */
    public void syncSheetLevelToDb(Long nodeMeasureId, MeasureUploadRowDto row) {
        if (nodeMeasureId == null || row == null) {
            return;
        }
        MeasureLevelCode sheetLevel = MassUploadApplyCellSupport.parseMeasureLevelCell(
                MassUploadApplyCellSupport.cell(row, MassUploadHeader.MEASURE_LEVEL));
        if (sheetLevel == null) {
            return;
        }
        if (sheetLevel == MeasureLevelCode.IL3 || sheetLevel == MeasureLevelCode.IL4) {
            return;
        }
        measureLevelUpPort.updateMeasureLevelCode(nodeMeasureId, sheetLevel.getCode());
        if (sheetLevel != MeasureLevelCode.IL0) {
            measureLevelChangeHistoryUseCase.changeLevel(nodeMeasureId, sheetLevel.getCode());
        }
    }
}
