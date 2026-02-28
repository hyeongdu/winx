package com.lge.winx.biz.measure.nodemeasure.application.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * IL2 임시저장 시 measure 6개 필드(currency, frequency, customized, description, assumption, measure account)별 변경 여부.
 * 이력·로그 UseCase 호출은 frequency, customized, description, assumption 4개 필드 변경 시에만 수행.
 */
@Getter
@Setter
@NoArgsConstructor
public class MeasureTemporarySaveChangeFlags {

    private boolean changedFrequency;
    private boolean changedCustomized;
    private boolean changedDescription;
    private boolean changedAssumption;
    private boolean changedCurrency;
    private boolean changedMeasureAccount;

    /** frequency, customized, measure description, Assumption of Measure 4개 중 하나라도 변경되었는지 */
    public boolean isAnyOfFourFieldsForHistoryChanged() {
        return changedFrequency || changedCustomized || changedDescription || changedAssumption;
    }
}
