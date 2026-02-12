package com.lge.winx.common.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 포텐셜 변경 유형 코드 (com_code.group_code = 'potential_change_type')
 */
@Getter
@RequiredArgsConstructor
public enum ComPotentialChangeTypeCode {

    INITIAL_REGISTRATION("00", "최초등록"),
    UPDATE("01", "수정"),
    ;

    private final String code;
    private final String name;

    public static ComPotentialChangeTypeCode fromCode(String code) {
        for (ComPotentialChangeTypeCode e : values()) {
            if (e.getCode().equals(code)) {
                return e;
            }
        }
        throw new IllegalArgumentException("Unknown potential_change_type: " + code);
    }
}
