package com.lge.winx.biz.measure.nodemeasure.application.dto;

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
}
