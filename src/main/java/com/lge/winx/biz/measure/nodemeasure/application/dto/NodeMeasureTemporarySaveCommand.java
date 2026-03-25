package com.lge.winx.biz.measure.nodemeasure.application.dto;

import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveNodeMeasureTemporaryRequest;
import com.lge.winx.fx.domain.enums.CurrencyCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** 기존 measure 임시저장(업데이트) 시 사용하는 커맨드. initiative 변경 시 해당 initiative staffing을 함께 반영할 수 있음. */
@Getter
@Setter
@NoArgsConstructor
public class NodeMeasureTemporarySaveCommand {

    private static final Logger log = LoggerFactory.getLogger(NodeMeasureTemporarySaveCommand.class);

    private Long initiativeId;
    private String name;
    private String legalEntityCode;
    private String costCenterCode;
    private String departmentCode;
    private Long measureOwnerId;
    private Long pmoId;
    private Long moduleLeaderId;
    private Long moduleControllerId;
    private Long boardCoachId;
    private Integer startYear;
    private Integer endYear;
    private String measureTypeCode;
    private String currencyCode;

    public static NodeMeasureTemporarySaveCommand of(SaveNodeMeasureTemporaryRequest request, Long initiativeId) {
        NodeMeasureTemporarySaveCommand command = new NodeMeasureTemporarySaveCommand();
        command.setInitiativeId(initiativeId);
        command.setName(request.getName());
        command.setLegalEntityCode(request.getLegalEntityCode());
        command.setCostCenterCode(request.getCostCenterCode());
        command.setDepartmentCode(request.getDepartmentCode());
        command.setMeasureOwnerId(request.getMeasureOwnerId());
        command.setStartYear(request.getStartYear());
        command.setEndYear(request.getEndYear());
        command.setMeasureTypeCode(request.getMeasureTypeCode());
        command.setCurrencyCode(resolveCurrencyCode(request.getCurrency()));
        return command;
    }

    private static String resolveCurrencyCode(String currency) {
        if (currency == null || currency.isBlank()) {
            return null;
        }
        try {
            return CurrencyCode.fromCode(currency.trim()).getCode();
        } catch (IllegalArgumentException e) {
            log.warn("Lookup FX currency code: not a known CurrencyCode; ignored. raw={}", currency.trim());
            return null;
        }
    }
}
