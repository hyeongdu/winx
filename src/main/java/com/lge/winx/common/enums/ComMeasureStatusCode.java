package com.lge.winx.common.enums;

import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 메저 상태 코드 (com_code.group_code = 'measure_status_code')
 */
@Getter
@RequiredArgsConstructor
public enum ComMeasureStatusCode {

    /** 메저 시작 상태 */
    START("00", "Started"),
    /** 메저 완료 상태 */
    COMPLETED("01", "Completed"),
    /** 메저 드랍 상태 */
    DROP("02", "Dropped"),
    /** 메저 생성 상태 */
    Ready("04", "Not Started"),
    ;

    private final String code;
    private final String name;

    public static ComMeasureStatusCode fromCode(String code) {
        if (code == null) {
            throw new CustomApiException(BaseErrorCode.MEASURE_STATUS_INVALID, "measure_status_code must not be null");
        }
        if (code.isBlank()) {
            throw new CustomApiException(BaseErrorCode.MEASURE_STATUS_INVALID, "measure_status_code must not be blank");
        }
        for (ComMeasureStatusCode e : values()) {
            if (e.getCode().equals(code)) {
                return e;
            }
        }
        throw new CustomApiException(BaseErrorCode.MEASURE_STATUS_INVALID, "Unknown measure_status_code: " + code);
    }
}
