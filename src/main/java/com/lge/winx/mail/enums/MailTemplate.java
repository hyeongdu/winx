package com.lge.winx.mail.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 메일 템플릿 정의 (SMTP 발송용)
 *
 * <p>
 * 프로젝트·템플릿을 enum으로 관리합니다. 템플릿 내부에서는 무조건 {@code data.xxx} 로 데이터를 참조합니다.
 * </p>
 */
@RequiredArgsConstructor
@Getter
public enum MailTemplate {

    /** 승인 대기 문서 */
    APPROVAL(
            "mail/approval",
            "[WinX] 결재 요청이 도착했습니다",
            "data",
            "승인 대기 문서 알림"),

    /** 승인 독촉 (일배치 등: 미처리 승인 요청 목록 요약) */
    APPROVAL_REMINDER(
            "mail/approval-reminder",
            "[WinX] 승인 독촉 안내",
            "data",
            "승인 독촉 메일"),

    /** 월별 마감 미제출 알림 */
    SUBMISSION_UNSUBMITTED(
            "mail/submission-unsubmitted",
            "[WinX] 월별 마감 미제출 안내",
            "data",
            "월별 마감 미제출 알림"),

    /** 월별 마감기간 도래 알림 */
    SUBMISSION_DEADLINE(
            "mail/submission-deadline",
            "[WinX] 월별 마감기간 도래 안내",
            "data",
            "월별 마감기간 도래 알림");

    private final String templateName;
    private final String subject;
    private final String variableName;
    private final String description;
}
