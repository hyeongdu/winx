package com.lge.winx.common.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 승인자 승인 상태 코드 (com_code.group_code = 'approval_approver_status_code')
 */
@Getter
@RequiredArgsConstructor
public enum ComApprovalApproverStatusCode {

    REQUEST("00", "요청"),
    APPROVED("01", "승인"),
    RE_REVIEW("02", "재검토"),  // 반려 동일
    APPROVAL_CANCELLED("03", "승인 취소"),
    REQUEST_CANCELLED("04", "요청 취소"),
    SKIPPED_BY_APPROVAL_CANCEL("05", "승인 취소로 미진행"),
    ;

    private final String code;
    private final String name;

    public static ComApprovalApproverStatusCode fromCode(String code) {
        for (ComApprovalApproverStatusCode e : values()) {
            if (e.getCode().equals(code)) {
                return e;
            }
        }
        throw new IllegalArgumentException("Unknown approval_approver_status_code: " + code);
    }
}
