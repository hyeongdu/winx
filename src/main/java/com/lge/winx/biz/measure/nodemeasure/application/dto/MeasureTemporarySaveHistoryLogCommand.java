package com.lge.winx.biz.measure.nodemeasure.application.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * IL2에서 IL1 임시저장 시 measure 4개 필드(frequency, customized, description, assumption) 변경 이력 기록용 Command.
 * <p>호출 전에 measure 테이블은 이미 업데이트된 상태이므로, 적용된 새 값과 어떤 필드가 변경되었는지만 담아 전달한다.</p>
 */
@Getter
@Setter
@NoArgsConstructor
public class MeasureTemporarySaveHistoryLogCommand {

    private Long measureId;
    private Long nodeBusinessId;
    private String measureLevelCode;
    private String requesterId;

    /** 적용된 새 값 (frequency, customized, measure description, Assumption of Measure) */
    private String measureFrequencyCode;
    private String measureCustomizedCode;
    private String description;
    private String assumptionOfMeasure;

    /** 변경된 필드만 true. 구현체에서 measure_history·measure_log 기록 시 참고 */
    private boolean isChangedFrequency;
    private boolean isChangedCustomized;
    private boolean isChangedDescription;
    private boolean isChangedAssumptionOfMeasure;
}
