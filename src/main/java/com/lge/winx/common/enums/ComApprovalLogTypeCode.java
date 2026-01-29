package com.lge.winx.common.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 승인 로그 유형 코드 (com_code.group_code = 'approval_log_type_code')
 */
@Getter
@RequiredArgsConstructor
public enum ComApprovalLogTypeCode {

    REQUEST("00", "요청"),
    APPROVED("01", "승인"),
    CANCELLED("02", "요청 취소"),
    RE_REVIEW("03", "재검토"),
    APPROVAL_CANCELLED("04", "승인 취소"),
    ;

    private final String code;
    private final String name;

    public static ComApprovalLogTypeCode fromCode(String code) {
        for (ComApprovalLogTypeCode e : values()) {
            if (e.getCode().equals(code)) {
                return e;
            }
        }
        throw new IllegalArgumentException("Unknown approval_log_type_code: " + code);
    }
}
