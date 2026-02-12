package com.lge.winx.common.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 태스크 변경 유형 코드 (com_code.group_code = 'task_change_type')
 */
@Getter
@RequiredArgsConstructor
public enum ComTaskChangeTypeCode {

    INITIAL_REGISTRATION("00", "최초등록"),
    UPDATE("01", "수정"),
    ;

    private final String code;
    private final String name;

    public static ComTaskChangeTypeCode fromCode(String code) {
        for (ComTaskChangeTypeCode e : values()) {
            if (e.getCode().equals(code)) {
                return e;
            }
        }
        throw new IllegalArgumentException("Unknown task_change_type: " + code);
    }
}
