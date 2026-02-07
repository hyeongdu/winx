package com.lge.winx.biz.measure.nodemeasure.application.dto;

import com.lge.winx.biz.measure.nodemeasure.api.dto.CreateNodeMeasureRequest;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class NodeMeasureHistoryCreateCommand {
    private Long nodeMeasureId;
    private Long nodeBusinessId;
    private String trackingId;
    private String description;
    private String measureLevelCode;
    private String measureTypeCode;
    private Long measureOwnerId;
    private Long pmoId;
    private Long moduleControllerId;
    private Long moduleLeaderId;
    private Long boardCoachId;
    private String measureStatusCode;
    private String measureFrequencyCode;
    private String measureCustomizedCode;
    private String assumptionOfMeasure;
    private Boolean isActive;
    private Integer version;
    private String measureChangeTypeCode;

    public static NodeMeasureHistoryCreateCommand of(CreateNodeMeasureRequest request,
                                                     Long nodeMeasureId,
                                                     String trackingId,
                                                     String measureLevelCode,
                                                     String measureStatusCode,
                                                     String measureChangeTypeCode) {
        NodeMeasureHistoryCreateCommand command = new NodeMeasureHistoryCreateCommand();
        command.setNodeMeasureId(nodeMeasureId);
        command.setNodeBusinessId(request.getBusinessId());
        command.setTrackingId(trackingId);
        command.setMeasureLevelCode(measureLevelCode);
        command.setMeasureOwnerId(request.getMeasureOwnerId());
        command.setPmoId(request.getPmoId());
        command.setModuleControllerId(request.getModuleControllerId());
        command.setModuleLeaderId(request.getModuleLeaderId());
        command.setBoardCoachId(request.getBoardCoachId());
        command.setMeasureStatusCode(measureStatusCode);
        command.setMeasureChangeTypeCode(measureChangeTypeCode);
        return command;
    }
}
