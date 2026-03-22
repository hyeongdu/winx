package com.lge.winx.biz.measure.massupload.application.apply;

import com.lge.winx.biz.measure.massupload.application.constants.MassUploadHeader;
import com.lge.winx.biz.measure.massupload.application.dto.ApplyContext;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureTaskPotentialDto;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureUploadRowDto;
import com.lge.winx.biz.measure.massupload.application.support.MassUploadCurrencyResolver;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureCommandPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Measure IL1 구간 필드(임시저장) 반영 — 신규 생성 직후 엑셀 파싱값 적용.
 */
@Component
@RequiredArgsConstructor
public class MassUploadMeasureIl1FieldsApplier {

    private final NodeMeasureCommandPort nodeMeasureCommandPort;

    public void applyTemporaryIl1FromNewMeasureRow(Long measureId, MeasureUploadRowDto row, MeasureTaskPotentialDto dto, ApplyContext ctx, String updId) {
        String description = MassUploadApplyCellSupport.cell(row, MassUploadHeader.DESCRIPTION);
        String assumptionOfMeasure = MassUploadApplyCellSupport.cell(row, MassUploadHeader.ASSUMPTION);
        String measureFrequencyCode = MassUploadApplyCellSupport.resolveCodeFromMap(
                MassUploadApplyCellSupport.cell(row, MassUploadHeader.FREQUENCY), ctx.getFrequencyNameEnToCode());
        String measureCustomizedCode = MassUploadApplyCellSupport.resolveCodeFromMap(
                MassUploadApplyCellSupport.cell(row, MassUploadHeader.CUSTOMIZED), ctx.getCustomizedNameToCode());
        String ohAccountRaw = MassUploadApplyCellSupport.cell(row, MassUploadHeader.OH_ACCOUNT);
        String measureAccountCode = MassUploadApplyCellSupport.resolveOhAccountCode(
                ohAccountRaw, ctx.getOhAccountValidCodes(), ctx.getOhAccountNameEnToCode());
        String sheetCurrency = MassUploadCurrencyResolver.toCurrencyCode(MassUploadApplyCellSupport.cell(row, MassUploadHeader.CURRENCY));
        String currencyCode = MassUploadCurrencyResolver.unifiedCurrencyFromPotentialRows(dto != null ? dto.getPotentialRows() : null)
                .orElse(sheetCurrency);
        nodeMeasureCommandPort.updateTemporaryForIL1(measureId, measureCustomizedCode, measureFrequencyCode, measureAccountCode,
                description, assumptionOfMeasure, MassUploadCurrencyResolver.coalesceMeasureCurrency(currencyCode), updId);
    }
}
