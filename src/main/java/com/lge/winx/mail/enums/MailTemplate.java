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
            "[WinX] 미승인 안내",
            "data",
            "미승인 메일"),

    /** 월별 마감 미제출 알림 */
    SUBMISSION_UNSUBMITTED(
            "mail/submission-unsubmitted",
            "[WinX] 월별 마감 미제출 안내",
            "data",
            "월별 마감 미제출 알림"),

    /** 제출 마감 N일 전 도래 알림 (일배치, N은 설정 파라미터) */
    SUBMISSION_DEADLINE_REMINDER(
            "mail/submission-deadline-reminder",
            "[WinX] 제출 마감 안내",
            "data",
            "제출 마감 N일 전 도래 메일"),

    /** 레벨 상향 승인 요청 (IL1~IL4, To/CC/제목 규격 적용) */
    LEVEL_UP_APPROVAL_REQUEST(
            "mail/level-up-approval-request",
            "[LG WinX] 레벨 상향 승인 요청",
            "data",
            "레벨 상향 승인 요청 메일"),

    /** 레벨 상향 최종 승인 완료 (2.2: To=Owner, CC=Controller·ML·PMO) */
    LEVEL_UP_APPROVAL_COMPLETE(
            "mail/level-up-approval-complete",
            "[LG WinX] 레벨 상향 승인 완료",
            "data",
            "레벨 상향 승인 완료 메일"),

    /** 레벨 상향 재검토 요청 (2.3: 반려 시, To=Owner, CC=Controller·ML·PMO) */
    LEVEL_UP_RE_REVIEW_REQUEST(
            "mail/level-up-re-review-request",
            "[LG WinX] 재검토 요청",
            "data",
            "레벨 상향 재검토 요청 메일"),

    /** 레벨 상향 승인 취소 (IL2 순차: 선행 승인 철회, To=Owner, CC=Controller·ML·PMO) */
    LEVEL_UP_APPROVAL_CANCELED(
            "mail/level-up-approval-canceled",
            "[LG WinX] 승인 취소",
            "data",
            "레벨 상향 승인 취소 메일"),

    /** Drop 승인 요청 (3.1: To=Controller·ML·PMO, 참조 없음) */
    DROP_REQUEST(
            "mail/drop-request",
            "[LG WinX] Drop 요청",
            "data",
            "Drop 승인 요청 메일"),

    /** 권한 이관 승인 요청 (4.1: To=PMO, CC=Controller·Module Leader) */
    AUTHORITY_TRANSFER_REQUEST(
            "mail/authority-transfer-request",
            "[LG WinX] 권한 이관 요청",
            "data",
            "권한 이관 승인 요청 메일"),

    /** 권한 이관 승인 완료 (4.2: To=기존 Owner·신규 Owner, CC=Controller·ML·PMO) */
    AUTHORITY_TRANSFER_APPROVAL_COMPLETE(
            "mail/authority-transfer-approval-complete",
            "[LG WinX] 권한 이관 승인 완료",
            "data",
            "권한 이관 승인 완료 메일");

    private final String templateName;
    private final String subject;
    private final String variableName;
    private final String description;
}
