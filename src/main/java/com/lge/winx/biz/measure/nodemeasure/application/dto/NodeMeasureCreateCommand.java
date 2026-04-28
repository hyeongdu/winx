package com.lge.winx.biz.measure.nodemeasure.application.dto;

import com.lge.winx.biz.measure.nodemeasure.api.dto.CreateNodeMeasureRequest;
import com.lge.winx.fx.domain.enums.CurrencyCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class NodeMeasureCreateCommand {
    private String trackingId;
    private String measureLevelCode;
    private String measureStatusCode;
    private Long businessId;
    private String name;
    private String description;
    private Long initiativeId;
    private Long ownerId;
    private String currencyCode;
    private Long pmoId;
    private Long moduleLeaderId;
    private Long moduleControllerId;
    private Long boardCoachId;
    private Boolean isAuthInheritanceDetached;
    private String departmentCode;
    private String legalEntityCode;

    public static NodeMeasureCreateCommand of(CreateNodeMeasureRequest request,
                                              String trackingId,
                                              String measureLevelCode,
                                              String measureStatusCode) {
        NodeMeasureCreateCommand command = new NodeMeasureCreateCommand();
        command.setTrackingId(trackingId);
        command.setBusinessId(request.getBusinessId());
        command.setMeasureLevelCode(measureLevelCode);
        command.setMeasureStatusCode(measureStatusCode);
        command.setName(request.getName());
        command.setDescription(request.getDescription());
        command.setInitiativeId(request.getInitiativeId());
        command.setOwnerId(request.getMeasureOwnerId());
        command.setCurrencyCode(resolveCurrencyCode(request.getCurrency()));
        command.setPmoId(request.getPmoId());
        command.setModuleLeaderId(request.getModuleLeaderId());
        command.setModuleControllerId(request.getModuleControllerId());
        command.setBoardCoachId(request.getBoardCoachId());
        command.setIsAuthInheritanceDetached(request.getIsAuthInheritanceDetached());
        return command;
    }

    private static String resolveCurrencyCode(String currency) {
        if (currency == null || currency.isBlank()) {
            return CurrencyCode.KRW.getCode();
        }
        try {
            return CurrencyCode.fromCode(currency.trim()).getCode();
        } catch (IllegalArgumentException e) {
            return CurrencyCode.KRW.getCode();
        }
    }
}
