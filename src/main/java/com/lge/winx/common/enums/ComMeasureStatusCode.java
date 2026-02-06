package com.lge.winx.common.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 메저 상태 코드 (com_code.group_code = 'measure_status_code')
 */
@Getter
@RequiredArgsConstructor
public enum ComMeasureStatusCode {

    START("00", "Start"),
    COMPLETED("01", "Completed"),
    DROP("02", "Drop"),
    Ready("04", "Ready"),
    ;

    private final String code;
    private final String name;

    public static ComMeasureStatusCode fromCode(String code) {
        for (ComMeasureStatusCode e : values()) {
            if (e.getCode().equals(code)) {
                return e;
            }
        }
        throw new IllegalArgumentException("Unknown measure_status_code: " + code);
    }
}
