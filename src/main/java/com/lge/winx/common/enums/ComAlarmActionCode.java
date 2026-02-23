package com.lge.winx.common.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 알림 액션 코드 (com_code.group_code = 'alarm_action_code')
 */
@Getter
@RequiredArgsConstructor
public enum ComAlarmActionCode {

    APPROVAL_REQUEST("01", "승인 요청"),
    APPROVAL_COMPLETE("02", "승인 완료"),
    RECHECK_REQUEST("03", "재검토 요청"),
    APPROVAL_REJECTED("04", "승인 반려"),
    APPROVAL_CANCELED("05", "승인 취소"),
    DROP_REQUEST("06", "Drop 요청"),
    DROP_APPROVAL("07", "Drop 승인"),
    PERMISSION_TRANSFER_REQUEST("08", "권한 이관 요청"),
    PERMISSION_TRANSFER_APPROVAL("09", "권한 이관 승인"),
    TASK_COMPLETE("10", "Task 완료"),
    STATUS_CHANGE("11", "상태 변경"),
    MONTHLY_SUBMISSION("12", "월간 제출"),
    SUBMISSION_REMINDER("13", "제출 독촉"),
    APPROVAL_REMINDER("14", "승인 독촉"),
    NOTICE("15", "공지사항"),
    SYSTEM("16", "시스템 알림"),
    ;

    private final String code;
    private final String name;

    public static ComAlarmActionCode fromCode(String code) {
        for (ComAlarmActionCode e : values()) {
            if (e.getCode().equals(code)) {
                return e;
            }
        }
        throw new IllegalArgumentException("Unknown alarm_action_code: " + code);
    }
}
