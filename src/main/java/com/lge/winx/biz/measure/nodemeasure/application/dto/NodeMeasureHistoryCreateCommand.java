package com.lge.winx.biz.measure.nodemeasure.application.dto;

import java.time.LocalDateTime;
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
}
