package com.lge.winx.mail.dto;

import lombok.Builder;
import lombok.Getter;

/**
 * 제출 마감 7일 전 도래 알림 메일 DTO.
 * <p>
 * {@link com.lge.winx.mail.enums.MailTemplate#SUBMISSION_DEADLINE_REMINDER} 템플릿에 전달하는 데이터.
 * </p>
 */
@Getter
@Builder
public class SubmissionDeadlineReminderMailDto {

    /** 수신자 이름 (담당자/과제 소유자) */
    private final String recipientName;
    /** 사업명 */
    private final String businessName;
    /** 마감일 표시 문자열 (예: 2026-03-25 23:59) */
    private final String deadlineText;
    /** Submission Monitoring 페이지 이동 링크 URL (email-redirect 경유) */
    private final String link;
}
