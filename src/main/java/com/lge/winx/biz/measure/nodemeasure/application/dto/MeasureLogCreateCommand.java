package com.lge.winx.biz.measure.nodemeasure.application.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class MeasureLogCreateCommand {
    private Long nodeMeasureId;
    private String measureLevelCode;
    private String measureLogTargetCode;
    private String measureLogTypeCode;
    private Long refHistoryId;
    /** measure_log.version — 선택 */
    private Integer version;
}
