package com.lge.winx.common.enums;

import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 태스크 상태 코드 (com_code.group_code = 'task_status_code')
 */
@Getter
@RequiredArgsConstructor
public enum ComTaskStatusCode {
    NOT_STARTED("00", "Not Started"),
    STARTED("01", "Started"),
    COMPLETED("02", "Completed"),
    ;

    private final String code;
    private final String name;

    public static ComTaskStatusCode fromCode(String code) {
        for (ComTaskStatusCode e : values()) {
            if (e.getCode().equals(code)) {
                return e;
            }
        }
        throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
    }
}
