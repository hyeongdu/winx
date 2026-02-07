package com.lge.winx.biz.measure.nodemeasure.application.dto;

import com.lge.winx.biz.measure.nodemeasure.api.dto.CreateNodeMeasureRequest;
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
    private Long pmoId;
    private Long moduleLeaderId;
    private Long moduleControllerId;
    private Long boardCoachId;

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
        command.setPmoId(request.getPmoId());
        command.setModuleLeaderId(request.getModuleLeaderId());
        command.setModuleControllerId(request.getModuleControllerId());
        command.setBoardCoachId(request.getBoardCoachId());
        return command;
    }
}
