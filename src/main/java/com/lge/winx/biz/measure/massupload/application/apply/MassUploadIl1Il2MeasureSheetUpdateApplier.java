package com.lge.winx.biz.measure.massupload.application.apply;

import com.lge.winx.biz.measure.massupload.application.dto.ApplyContext;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureTaskPotentialDto;
import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureTemporarySaveCommand;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureCommandPort;
import com.lge.winx.common.enums.LegalEntityCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;

/**
 * IL1·IL2 — 기존 Measure에 대해 Measure Upload 시트: IL1/IL2 규칙으로 Legal Entity·부서 빈값 보정 후 IL0 코어 임시저장,
 * 이어서 IL1 전용 컬럼 임시저장. (IL1과 IL2는 시트 상 Measure 반영 규칙이 동일하고, Task/Potential 차이는
 * {@link MassUploadIl1MeasureGroupApplyProcessor} / {@link MassUploadIl2MeasureGroupApplyProcessor} 하위에서 처리.)
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MassUploadIl1Il2MeasureSheetUpdateApplier {

    private final MassUploadMeasureSheetUpdatePreparer massUploadMeasureSheetUpdatePreparer;
    private final NodeMeasureCommandPort nodeMeasureCommandPort;
    private final MassUploadMeasureIl1FieldsApplier massUploadMeasureIl1FieldsApplier;
    private final MassUploadApplyMeasureStatusApplier massUploadApplyMeasureStatusApplier;

    public void apply(Long nodeBusinessId, String mapKey, String trackingId, MeasureTaskPotentialDto dto, String updId,
                      ApplyContext ctx, Map<String, Long> groupKeyToNodeMeasureId) {
        Optional<MassUploadMeasureSheetUpdateContext> prepared = massUploadMeasureSheetUpdatePreparer.prepare(
                nodeBusinessId, mapKey, trackingId, dto, ctx, groupKeyToNodeMeasureId);
        if (prepared.isEmpty()) {
            return;
        }
        MassUploadMeasureSheetUpdateContext c = prepared.get();
        NodeMeasure measure = c.measure();
        String legalEntityCode = c.legalEntityCode();
        String departmentCode = c.departmentCode();
        // IL1/IL2: Legal Entity·부서 셀 비었을 때 시트 규칙에 맞게 보정
        if (legalEntityCode == null || legalEntityCode.isBlank()) {
            legalEntityCode = LegalEntityCode.NOT_APPLIED.getCode();
        }
        if (departmentCode == null || departmentCode.isBlank()) {
            departmentCode = measure.getDepartmentCode();
        }

        NodeMeasureTemporarySaveCommand command = MassUploadMeasureSheetUpdateCommandBuilder.buildTemporarySaveCommand(
                measure,
                c.name(),
                c.startYear(),
                c.endYear(),
                c.measureTypeCode(),
                legalEntityCode,
                departmentCode,
                c.measureOwnerId(),
                c.currencyCode());
        nodeMeasureCommandPort.updateTemporaryForIL0(measure.getId(), command, updId);
        massUploadMeasureIl1FieldsApplier.applyTemporaryIl1FromNewMeasureRow(measure.getId(), c.row(), dto, ctx, updId);
        massUploadApplyMeasureStatusApplier.applySheetMeasureStatusThenEnforceByLevel(measure.getId(), c.row());
        log.debug("[MassUpload] IL1/IL2 measure sheet updated trackingId={}", trackingId);
    }
}
