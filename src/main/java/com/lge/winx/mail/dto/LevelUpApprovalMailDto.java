package com.lge.winx.mail.dto;

import lombok.Builder;
import lombok.Getter;

/**
 * 레벨 상향 승인 요청 메일 DTO.
 * <p>
 * {@link com.lge.winx.mail.enums.MailTemplate#LEVEL_UP_APPROVAL_REQUEST} 템플릿에 전달.
 * 제목은 호출부에서 [LG WinX] [TRACKING_ID] ILn 승인 요청 형식으로 직접 지정.
 * </p>
 */
@Getter
@Builder
public class LevelUpApprovalMailDto {

    /** 수신자 이름 (To 담당자) */
    private final String recipientName;
    /** 요청자 이름 */
    private final String requesterName;
    /** 과제명 */
    private final String measureTitle;
    /** 요청 일시 (표시용, 예: 2026-03-17 14:00) */
    private final String requestDate;
    /** 레벨 단계 설명 (예: IL1 Identification 단계, IL2 Detailing 단계) */
    private final String levelStageDescription;
    /** My Approvals 페이지 링크 URL */
    private final String myApprovalsLink;
    /** 과제 TRACKING ID (표시용) */
    private final String trackingId;
}
