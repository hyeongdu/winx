package com.lge.winx.biz.measure.massupload.application.apply;

import com.lge.winx.biz.measure.massupload.application.constants.MassUploadHeader;
import com.lge.winx.biz.measure.massupload.application.dto.ApplyContext;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureTaskPotentialDto;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureUploadRowDto;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.common.enums.MeasureLevelCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Measure 그룹 1건에서 공통으로 쓰는 <b>시트 Measure 행 → DB 동기화</b>.
 * <p>신규(create 직후)와 기존(UPDATE 전 레벨로 프로세서가 정해진 뒤) 모두 같은 진입을 쓴다.</p>
 */
@Component
@RequiredArgsConstructor
public class MassUploadMeasureSheetRowSyncService {

    private final MassUploadMeasureIl0FieldsApplier massUploadMeasureIl0FieldsApplier;
    private final MassUploadMeasureIl1FieldsApplier massUploadMeasureIl1FieldsApplier;
    private final MassUploadMeasureSheetLevelApplier massUploadMeasureSheetLevelApplier;
    private final MassUploadApplyMeasureStatusApplier massUploadApplyMeasureStatusApplier;
    private final MassUploadIl0MeasureSheetUpdateApplier massUploadIl0MeasureSheetUpdateApplier;
    private final MassUploadIl1Il2MeasureSheetUpdateApplier massUploadIl1Il2MeasureSheetUpdateApplier;

    /**
     * 신규 Measure — create로 생긴 행에 대해 임시저장 IL0·IL1, 시트 레벨, Status 반영.
     * <p>IL1/IL2 신규는 레벨업과 동일하게 CHANGE_STATUS를 항상 기록한다.
     * IL0는 상태가 Ready로 고정되므로 변경 감지 시에만 기록한다.</p>
     */
    public void syncAfterNewMeasureCreate(NodeMeasure measure, MeasureTaskPotentialDto dto, ApplyContext ctx, String updId) {
        if (measure == null || dto == null || dto.getMeasureRow() == null) {
            return;
        }
        MeasureUploadRowDto row = dto.getMeasureRow();
        massUploadMeasureIl0FieldsApplier.applyTemporaryIl0FromNewMeasureRow(measure, row, dto, ctx, updId);
        massUploadMeasureIl1FieldsApplier.applyTemporaryIl1FromNewMeasureRow(measure.getId(), row, dto, ctx, updId);
        massUploadMeasureSheetLevelApplier.syncSheetLevelToDb(measure.getId(), row);

        MeasureLevelCode sheetLevel = MassUploadApplyCellSupport.parseMeasureLevelCell(
                MassUploadApplyCellSupport.cell(row, MassUploadHeader.MEASURE_LEVEL));
        if (sheetLevel == MeasureLevelCode.IL1 || sheetLevel == MeasureLevelCode.IL2) {
            massUploadApplyMeasureStatusApplier.applySheetMeasureStatusThenEnforceByLevelForNewMeasure(measure.getId(), row);
        } else {
            massUploadApplyMeasureStatusApplier.applySheetMeasureStatusThenEnforceByLevel(measure.getId(), row);
        }
    }

    /**
     * 기존 Measure — DB {@code measure_level_code}(IL0 vs IL1/IL2)에 맞는 시트 반영기를 호출한다.
     */
    public void syncExistingMeasureSheet(Long nodeBusinessId, String mapKey, String trackingId,
                                         MeasureTaskPotentialDto dto, String updId, ApplyContext ctx,
                                         Map<String, Long> groupKeyToNodeMeasureId, String levelCode) {
        if (dto.getMeasureRow() == null) {
            // 기등록: Measure Upload 행 없이 Task/Potential만 반영 — 시트 기반 Measure 필드 갱신 없음
            return;
        }
        if (MeasureLevelCode.IL0.getCode().equals(levelCode)) {
            massUploadIl0MeasureSheetUpdateApplier.apply(nodeBusinessId, mapKey, trackingId, dto, updId, ctx, groupKeyToNodeMeasureId);
        } else if (MeasureLevelCode.IL1.getCode().equals(levelCode) || MeasureLevelCode.IL2.getCode().equals(levelCode)) {
            massUploadIl1Il2MeasureSheetUpdateApplier.apply(nodeBusinessId, mapKey, trackingId, dto, updId, ctx, groupKeyToNodeMeasureId);
        }
    }
}
