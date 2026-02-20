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

    NOT_STARTED("01", "시작 전"),
    IN_PROGRESS("02", "진행 중"),
    COMPLETED("03", "완료"),
    ON_HOLD("04", "보류"),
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
