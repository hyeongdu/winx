package com.lge.winx.common.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Measure 레벨 코드 (measure_level 테이블 기준)
 */
@Getter
@RequiredArgsConstructor
public enum MeasureLevelCode {

    STARTED("00", "STARTED", "IL0", "시작됨 - Measure 생성 시 자동 설정"),
    IDENTIFICATION("01", "IDENTIFICATION", "IL1", "식별 - GATE 단계"),
    DETAILING("02", "DETAILING", "IL2", "상세화 - GATE 단계"),
    IMPLEMENTATION("03", "IMPLEMENTATION", "IL3", "구현 - GATE 단계"),
    REALIZATION("04", "REALIZATION", "IL4", "실현 - GATE 단계"),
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
