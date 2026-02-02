package com.lge.winx.common.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Measure 레벨 코드 (measure_level 테이블 기준)
 */
@Getter
@RequiredArgsConstructor
public enum MeasureLevelCode {

    IDENTIFICATION("00", "IDENTIFICATION", "IL0", "식별"),
    PLAN("01", "PLAN", "IL1", "상세화"),
    IMPLEMENTATION("02", "IMPLEMENTATION", "IL2", "구현"),
    REALIZATION("03", "REALIZATION", "IL3", "실현"),
    REALIZATION_APPROVED("04", "REALIZATION_APPROVED", "IL4", "실현 최종 승인"),
    ;

    private final String code;
    private final String levelupActionName;
    private final String gateLevelName;
    private final String description;

    public static MeasureLevelCode fromCode(String code) {
        for (MeasureLevelCode level : values()) {
            if (level.getCode().equals(code)) {
                return level;
            }
        }
        throw new IllegalArgumentException("Unknown measure level code: " + code);
    }

}
