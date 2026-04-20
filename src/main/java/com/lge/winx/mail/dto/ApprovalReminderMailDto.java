package com.lge.winx.mail.dto;

import lombok.Builder;
import lombok.Getter;

/**
 * 승인 독촉 메일 DTO.
 * <p>
 * {@link com.lge.winx.mail.enums.MailTemplate#APPROVAL_REMINDER} 템플릿에 전달하는 데이터.
 * 일배치 등에서 (승인자, 사업) 단위로 미처리 Measure 목록을 요약해 발송할 때 사용.
 * </p>
 */
@Getter
@Builder
public class ApprovalReminderMailDto {

    /** 결재자 이름 (수신자). 메일 인사말에 사용 */
    private final String approverName;
    /** 미처리 Measure 목록 표시용 문자열 (예: "M00001, M00002, M00003") */
    private final String measureIdListText;
    /** 결재 페이지 이동 링크 URL (email-redirect 경유) */
    private final String myApprovalsLink;
}
