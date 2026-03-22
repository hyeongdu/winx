package com.lge.winx.biz.measure.massupload.application.apply;

import com.lge.winx.biz.measure.massupload.application.support.MassUploadCurrencyResolver;
import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureTemporarySaveCommand;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;

/**
 * Measure Upload 시트 → {@link NodeMeasureTemporarySaveCommand} (IL0 코어 임시저장용).
 */
public final class MassUploadMeasureSheetUpdateCommandBuilder {

    private MassUploadMeasureSheetUpdateCommandBuilder() {
    }

    /**
     * 엑셀에서 온 값이 있으면 우선하고, 없으면 DB({@code measure}) 값 유지.
     */
    public static NodeMeasureTemporarySaveCommand buildTemporarySaveCommand(
            NodeMeasure measure,
            String name,
            Integer startYear,
            Integer endYear,
            String measureTypeCode,
            String legalEntityCode,
            String departmentCode,
            Long measureOwnerId,
            String currencyCode) {
        NodeMeasureTemporarySaveCommand command = new NodeMeasureTemporarySaveCommand();
        command.setInitiativeId(measure.getNodeInitiativeId());
        command.setName(name != null && !name.isBlank() ? name : measure.getName());
        command.setLegalEntityCode(legalEntityCode != null ? legalEntityCode : measure.getMeasureLegalEntityCode());
        command.setCostCenterCode(measure.getMeasureCostCenterCode());
        command.setDepartmentCode(departmentCode != null ? departmentCode : measure.getDepartmentCode());
        command.setMeasureOwnerId(measureOwnerId != null ? measureOwnerId : measure.getMeasureOwnerId());
        command.setPmoId(measure.getPmoId());
        command.setModuleLeaderId(measure.getModuleLeaderId());
        command.setModuleControllerId(measure.getModuleControllerId());
        command.setBoardCoachId(measure.getBoardCoachId());
        command.setStartYear(startYear != null ? startYear : measure.getStartYear());
        command.setEndYear(endYear != null ? endYear : measure.getEndYear());
        command.setMeasureTypeCode(measureTypeCode != null ? measureTypeCode : measure.getMeasureTypeCode());
        command.setCurrencyCode(MassUploadCurrencyResolver.coalesceMeasureCurrency(currencyCode, measure.getCurrencyCode()));
        return command;
    }
}
