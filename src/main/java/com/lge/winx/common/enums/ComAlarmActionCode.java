package com.lge.winx.common.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 알림 액션 코드 (com_code.group_code = 'alarm_action_code')
 * 다국어: name(한글), nameEn(영문)
 */
@Getter
@RequiredArgsConstructor
public enum ComAlarmActionCode {

    APPROVAL_REQUEST("01", "승인 요청", "Approval Request"),
    APPROVAL_COMPLETE("02", "승인 완료", "Approval Complete"),
    RECHECK_REQUEST("03", "재검토 요청", "Recheck Request"),
    APPROVAL_REJECTED("04", "승인 반려", "Approval Rejected"),
    APPROVAL_CANCELED("05", "승인 취소", "Approval Canceled"),
    DROP_REQUEST("06", "Drop 요청", "Drop Request"),
    DROP_APPROVAL("07", "Drop 승인", "Drop Approval"),
    PERMISSION_TRANSFER_REQUEST("08", "권한 이관 요청", "Authority Transfer Request"),
    PERMISSION_TRANSFER_APPROVAL("09", "권한 이관 승인", "Authority Transfer Approval"),
    TASK_COMPLETE("10", "Task 완료", "Task Complete"),
    STATUS_CHANGE("11", "상태 변경", "Status Change"),
    MONTHLY_SUBMISSION("12", "월간 제출", "Monthly Submission"),
    SUBMISSION_REMINDER("13", "제출 독촉", "Submission Reminder"),
    APPROVAL_REMINDER("14", "승인 독촉", "Approval Reminder"),
    NOTICE("15", "공지사항", "Notice"),
    SYSTEM("16", "시스템 알림", "System"),
    ;

    private final String code;
    private final String name;
    private final String nameEn;

    public static ComAlarmActionCode fromCode(String code) {
        for (ComAlarmActionCode e : values()) {
            if (e.getCode().equals(code)) {
                return e;
            }
        }
        throw new IllegalArgumentException("Unknown alarm_action_code: " + code);
    }
}
