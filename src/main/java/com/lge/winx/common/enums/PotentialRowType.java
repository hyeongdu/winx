package com.lge.winx.common.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Financial Effect / Realization row의 type 구분.
 * RealizationRowResponse.type, ExecutionSectionResponse.financialEffects 등에서 공통 사용.
 */
@Getter
@RequiredArgsConstructor
public enum PotentialRowType {

    PLAN("PLAN"),
    ACTFC("ACTFC"),
    ACT_FC("ACT/Fc"),
    REALIZATION("REALIZATION"),
    PREVIOUS_MONTH("Previous Month"),
    VS_PLAN("vs Plan"),
    VS_PM("vs PM"),
    GAP("GAP"),
    ;

    private final String value;
}
