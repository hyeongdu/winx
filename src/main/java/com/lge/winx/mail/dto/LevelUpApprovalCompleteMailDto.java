package com.lge.winx.mail.dto;

import lombok.Builder;
import lombok.Getter;

/**
 * 레벨 상향 승인 완료 메일(2.2 규격) 템플릿용 DTO.
 */
@Getter
@Builder
public class LevelUpApprovalCompleteMailDto {

    /** To 수신자(Measure Owner) 표시명 */
    private final String recipientName;
    private final String measureTitle;
    private final String trackingId;
    /** 예: IL1 승인 완료 */
    private final String completedSummary;
    /** IL1~IL3: 다음 단계 활성화 문구, IL4는 null */
    private final String nextStageSummary;
    /** Process 화면 URL (미설정 시 버튼 미표시) */
    private final String processScreenLink;
}
