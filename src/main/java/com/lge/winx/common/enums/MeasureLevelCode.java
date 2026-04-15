package com.lge.winx.common.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Measure 레벨 코드 (measure_level 테이블 기준)
 */
@Getter
@RequiredArgsConstructor
public enum MeasureLevelCode {

    IL0("00", "READY", "IL0", "시작"),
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

    /** DB {@code measure_level_code} 공통코드(00, 01) 기준. */
    public static boolean isIl0OrIl1(String measureLevelCode) {
        if (measureLevelCode == null || measureLevelCode.isBlank()) {
            return false;
        }
        String raw = measureLevelCode.trim();
        return IL0.getCode().equalsIgnoreCase(raw)
                || IL1.getCode().equalsIgnoreCase(raw);
    }

    /** DB {@code measure_level_code} 공통코드(02~04) 기준. */
    public static boolean isIl2OrHigher(String measureLevelCode) {
        if (measureLevelCode == null || measureLevelCode.isBlank()) {
            return false;
        }
        String raw = measureLevelCode.trim();
        return IL2.getCode().equalsIgnoreCase(raw)
                || IL3.getCode().equalsIgnoreCase(raw)
                || IL4.getCode().equalsIgnoreCase(raw);
    }

}
