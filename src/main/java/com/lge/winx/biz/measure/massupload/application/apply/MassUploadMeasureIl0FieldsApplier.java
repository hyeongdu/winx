package com.lge.winx.biz.measure.massupload.application.apply;

import com.lge.winx.biz.measure.massupload.application.constants.MassUploadHeader;
import com.lge.winx.biz.measure.massupload.application.dto.ApplyContext;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureUploadRowDto;
import com.lge.winx.biz.measure.massupload.application.support.MassUploadCurrencyResolver;
import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureTemporarySaveCommand;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureCommandPort;
import com.lge.winx.common.enums.CostCenterCode;
import com.lge.winx.common.enums.LegalEntityCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Measure IL0 구간 필드(임시저장) 반영 — 신규 생성 직후 엑셀 파싱값 적용.
 */
@Component
@RequiredArgsConstructor
public class MassUploadMeasureIl0FieldsApplier {

    private final NodeMeasureCommandPort nodeMeasureCommandPort;

    public void applyTemporaryIl0FromNewMeasureRow(NodeMeasure measure, MeasureUploadRowDto row, ApplyContext ctx, String updId) {
        Integer startYear = MassUploadApplyCellSupport.parseYear(MassUploadApplyCellSupport.cell(row, MassUploadHeader.START_YEAR));
        Integer endYear = MassUploadApplyCellSupport.parseYear(MassUploadApplyCellSupport.cell(row, MassUploadHeader.END_YEAR));
        String measureTypeCode = MassUploadApplyCellSupport.resolveCodeFromMap(
                MassUploadApplyCellSupport.cell(row, MassUploadHeader.MEASURE_TYPE), ctx.getMeasureTypeNameEnToCode());
        String legalEntityCode = MassUploadApplyCellSupport.resolveCodeFromMap(
                MassUploadApplyCellSupport.cell(row, MassUploadHeader.LEGAL_ENTITY), ctx.getLegalEntityNameEnToCode());
        String departmentCode = MassUploadApplyCellSupport.resolveDepartmentCode(
                MassUploadApplyCellSupport.cell(row, MassUploadHeader.DEPARTMENT), ctx);
        String currencyCode = MassUploadCurrencyResolver.toCurrencyCode(MassUploadApplyCellSupport.cell(row, MassUploadHeader.CURRENCY));
        if (legalEntityCode == null || legalEntityCode.isBlank()) {
            legalEntityCode = LegalEntityCode.NOT_APPLIED.getCode();
        }

        NodeMeasureTemporarySaveCommand command = new NodeMeasureTemporarySaveCommand();
        command.setInitiativeId(measure.getNodeInitiativeId());
        command.setName(measure.getName());
        command.setLegalEntityCode(legalEntityCode);
        command.setCostCenterCode(CostCenterCode.NOT_APPLIED.getCode());
        command.setDepartmentCode(departmentCode);
        command.setMeasureOwnerId(measure.getMeasureOwnerId());
        command.setPmoId(measure.getPmoId());
        command.setModuleLeaderId(measure.getModuleLeaderId());
        command.setModuleControllerId(measure.getModuleControllerId());
        command.setBoardCoachId(measure.getBoardCoachId());
        command.setStartYear(startYear);
        command.setEndYear(endYear);
        command.setMeasureTypeCode(measureTypeCode);
        command.setCurrencyCode(currencyCode != null ? currencyCode : "KRW");
        nodeMeasureCommandPort.updateTemporaryForIL0(measure.getId(), command, updId);
    }
}
