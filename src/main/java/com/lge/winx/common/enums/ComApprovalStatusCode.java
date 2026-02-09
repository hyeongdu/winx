package com.lge.winx.common.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 승인 상태 코드 (com_code.group_code = 'approval_status_code')
 */
@Getter
@RequiredArgsConstructor
public enum ComApprovalStatusCode {

    REQUEST("00", "요청"),
    APPROVED("01", "승인"),
    CANCELLED("02", "요청 취소"),
    RE_REVIEW("03", "재검토"),  // 반려 동일
    APPROVAL_CANCELLED("04", "승인 취소"),
    ;

    private final String code;
    private final String name;

    public static ComApprovalStatusCode fromCode(String code) {
        for (ComApprovalStatusCode e : values()) {
            if (e.getCode().equals(code)) {
                return e;
            }
        }
        throw new IllegalArgumentException("Unknown approval_status_code: " + code);
    }
}
