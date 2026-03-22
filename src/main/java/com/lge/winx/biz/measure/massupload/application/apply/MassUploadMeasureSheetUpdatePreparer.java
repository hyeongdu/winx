package com.lge.winx.biz.measure.massupload.application.apply;

import com.lge.winx.biz.measure.massupload.application.constants.MassUploadHeader;
import com.lge.winx.biz.measure.massupload.application.dto.ApplyContext;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureTaskPotentialDto;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureUploadRowDto;
import com.lge.winx.biz.measure.massupload.application.support.MassUploadCurrencyResolver;
import com.lge.winx.biz.measure.massupload.persistence.port.MassUploadMeasureQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;

/**
 * 기존 Measure 수정 — trackingId 조회, 그룹 맵 적재, 시트 행 파싱까지. 레벨별 보정·저장은 {@link MassUploadIl0MeasureSheetUpdateApplier} /
 * {@link MassUploadIl1Il2MeasureSheetUpdateApplier} 에서 이어감.
 */
@Component
@RequiredArgsConstructor
public class MassUploadMeasureSheetUpdatePreparer {

    private final MassUploadMeasureQueryPort massUploadMeasureQueryPort;
    private final MassUploadMeasureOwnerResolver massUploadMeasureOwnerResolver;

    /**
     * 대상 Measure가 없으면 empty.
     */
    public Optional<MassUploadMeasureSheetUpdateContext> prepare(Long nodeBusinessId, String mapKey, String trackingId,
                                                                MeasureTaskPotentialDto dto, ApplyContext ctx,
                                                                Map<String, Long> groupKeyToNodeMeasureId) {
        Optional<NodeMeasure> measureOpt = massUploadMeasureQueryPort.findByTrackingIdAndNodeBusinessId(trackingId, nodeBusinessId);
        if (measureOpt.isEmpty()) {
            return Optional.empty();
        }
        NodeMeasure measure = measureOpt.get();
        if (mapKey != null && groupKeyToNodeMeasureId != null) {
            groupKeyToNodeMeasureId.put(mapKey, measure.getId());
        }
        MeasureUploadRowDto row = dto.getMeasureRow();
        Integer startYear = MassUploadApplyCellSupport.parseYear(MassUploadApplyCellSupport.cell(row, MassUploadHeader.START_YEAR));
        Integer endYear = MassUploadApplyCellSupport.parseYear(MassUploadApplyCellSupport.cell(row, MassUploadHeader.END_YEAR));
        String name = MassUploadApplyCellSupport.cell(row, MassUploadHeader.MEASURE_NAME);
        String measureTypeCode = MassUploadApplyCellSupport.resolveCodeFromMap(
                MassUploadApplyCellSupport.cell(row, MassUploadHeader.MEASURE_TYPE), ctx.getMeasureTypeNameEnToCode());
        String legalEntityCode = MassUploadApplyCellSupport.resolveCodeFromMap(
                MassUploadApplyCellSupport.cell(row, MassUploadHeader.LEGAL_ENTITY), ctx.getLegalEntityNameEnToCode());
        String departmentCode = MassUploadApplyCellSupport.resolveDepartmentCode(
                MassUploadApplyCellSupport.cell(row, MassUploadHeader.DEPARTMENT), ctx);
        Long measureOwnerId = massUploadMeasureOwnerResolver.resolveMeasureOwnerId(
                MassUploadApplyCellSupport.cell(row, MassUploadHeader.MEASURE_OWNER));
        String sheetCurrency = MassUploadCurrencyResolver.toCurrencyCode(MassUploadApplyCellSupport.cell(row, MassUploadHeader.CURRENCY));
        String currencyCode = MassUploadCurrencyResolver.unifiedCurrencyFromPotentialRows(dto.getPotentialRows())
                .orElse(sheetCurrency);

        return Optional.of(new MassUploadMeasureSheetUpdateContext(
                measure, row, name, startYear, endYear, measureTypeCode, legalEntityCode, departmentCode, measureOwnerId, currencyCode));
    }
}
