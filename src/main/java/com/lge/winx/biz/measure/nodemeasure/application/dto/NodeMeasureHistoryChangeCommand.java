package com.lge.winx.biz.measure.nodemeasure.application.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * node_measure_history 변경 이력 전용 Command.
 * version은 resolver 정책에 따라 숫자 또는 null이 된다.
 * 변경된 필드만 is_changed_* = true, 나머지 false.
 */
@Getter
@Setter
@NoArgsConstructor
public class NodeMeasureHistoryChangeCommand {

    private Long nodeMeasureId;
    private Integer version;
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
    private Long fromNodeModuleId;
    private Long toNodeModuleId;
    private Long nodeInitiativeId;
    private String assumptionOfMeasure;
    private Boolean isActive;

    private String measureChangeTypeCode;

    /** 변경된 필드만 true, 나머지 false */
    private Boolean isChangedDescription;
    private Boolean isChangedMeasureLevelCode;
    private Boolean isChangedMeasureOwnerId;
    private Boolean isChangedPmoId;
    private Boolean isChangedModuleControllerId;
    private Boolean isChangedModuleLeaderId;
    private Boolean isChangedBoardCoachId;
    private Boolean isChangedIsActive;
    private Boolean isChangedMeasureStatusCode;
    private Boolean isChangedMeasureTypeCode;
    private Boolean isChangedMeasureFrequencyCode;
    private Boolean isChangedMeasureCustomizedCode;
    private Boolean isChangedAssumptionOfMeasure;
    private Boolean isChangedNodeModuleId;
    private Boolean isChangedNodeInitiativeId;

    private String currencyCode;
    private Boolean isChangedCurrencyCode;
}
