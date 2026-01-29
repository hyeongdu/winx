package com.lge.winx.common.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 메저 로그 대상 코드 (com_code.group_code = 'measure_log_target_code')
 */
@Getter
@RequiredArgsConstructor
public enum ComMeasureLogTargetCode {

    MEASURE("00", "Measure"),
    TASK("01", "Task"),
    POTENTIAL("02", "Potential"),
    APPROVAL("03", "Approval"),
    SUBMISSION("04", "Submission"),
    ;

    private final String code;
    private final String name;

    public static ComMeasureLogTargetCode fromCode(String code) {
        for (ComMeasureLogTargetCode e : values()) {
            if (e.getCode().equals(code)) {
                return e;
            }
        }
        throw new IllegalArgumentException("Unknown measure_log_target_code: " + code);
    }
}
