package com.lge.winx.biz.measure.massupload.application.apply;

import com.lge.winx.biz.measure.massupload.application.dto.ApplyContext;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureTaskPotentialDto;
import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureTemporarySaveCommand;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureCommandPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;

/**
 * IL0 — 기존 Measure에 대해 Measure Upload 시트(IL0 코어)만 임시저장 반영. IL1 전용 컬럼·IL1/IL2 시트 보정은 하지 않는다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MassUploadIl0MeasureSheetUpdateApplier {

    private final MassUploadMeasureSheetUpdatePreparer massUploadMeasureSheetUpdatePreparer;
    private final NodeMeasureCommandPort nodeMeasureCommandPort;
    private final MassUploadApplyMeasureStatusApplier massUploadApplyMeasureStatusApplier;

    public void apply(Long nodeBusinessId, String mapKey, String trackingId, MeasureTaskPotentialDto dto, String updId,
                      ApplyContext ctx, Map<String, Long> groupKeyToNodeMeasureId) {
        Optional<MassUploadMeasureSheetUpdateContext> prepared = massUploadMeasureSheetUpdatePreparer.prepare(
                nodeBusinessId, mapKey, trackingId, dto, ctx, groupKeyToNodeMeasureId);
        if (prepared.isEmpty()) {
            return;
        }
        MassUploadMeasureSheetUpdateContext c = prepared.get();
        // IL0: Legal Entity·부서 빈 셀에 대해 IL1/IL2용 NOT_APPLIED·유지 보정을 적용하지 않음 — 파싱 값 그대로 커맨드에 병합
        NodeMeasureTemporarySaveCommand command = MassUploadMeasureSheetUpdateCommandBuilder.buildTemporarySaveCommand(
                c.measure(),
                c.name(),
                c.startYear(),
                c.endYear(),
                c.measureTypeCode(),
                c.legalEntityCode(),
                c.departmentCode(),
                c.measureOwnerId(),
                c.currencyCode());
        nodeMeasureCommandPort.updateTemporaryForIL0(c.measure().getId(), command, updId);
        massUploadApplyMeasureStatusApplier.applySheetMeasureStatusThenEnforceByLevel(c.measure().getId(), c.row());
        log.debug("[MassUpload] IL0 measure sheet updated trackingId={}", trackingId);
    }
}
