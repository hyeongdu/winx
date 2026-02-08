package com.lge.winx.biz.measure.nodemeasure.application.dto;

import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveNodeMeasureTemporaryRequest;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 기존 measure 임시저장(업데이트) 시 사용하는 커맨드 */
@Getter
@Setter
@NoArgsConstructor
public class NodeMeasureTemporarySaveCommand {

    private Long initiativeId;
    private String name;
    private String legalEntityCode;
    private String costCenterCode;
    private Long measureOwnerId;
    private Integer startYear;
    private Integer endYear;
    private String measureTypeCode;

    public static NodeMeasureTemporarySaveCommand of(SaveNodeMeasureTemporaryRequest request, Long initiativeId) {
        NodeMeasureTemporarySaveCommand command = new NodeMeasureTemporarySaveCommand();
        command.setInitiativeId(initiativeId);
        command.setName(request.getName());
        command.setLegalEntityCode(request.getLegalEntityCode());
        command.setCostCenterCode(request.getCostCenterCode());
        command.setMeasureOwnerId(request.getMeasureOwnerId());
        command.setStartYear(request.getStartYear());
        command.setEndYear(request.getEndYear());
        command.setMeasureTypeCode(request.getMeasureTypeCode());
        return command;
    }
}
