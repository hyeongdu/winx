package com.lge.winx.common.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Measure 레벨 코드 (measure_level 테이블 기준)
 */
@Getter
@RequiredArgsConstructor
public enum MeasureLevelCode {

    IL0("00", "CREATION", "IL0", "시작"),
    IL1("01", "IDENTIFICATION", "IL1", "식별"),
    IL2("02", "PLAN", "IL2", "상세화"),
    IL3("03", "IMPLEMENTATION", "IL3", "구현"),
    IL4("04", "REALIZATION", "IL4", "실현"),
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
