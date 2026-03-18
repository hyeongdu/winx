package com.lge.winx.mail.dto;

import lombok.Builder;
import lombok.Getter;

/**
 * 레벨 상향 재검토 요청 메일(2.3 규격) 템플릿용 DTO.
 */
@Getter
@Builder
public class LevelUpReReviewRequestMailDto {

    private final String recipientName;
    private final String measureTitle;
    private final String trackingId;
    /** 예: IL2 */
    private final String levelName;
    /** 반려(재검토) 사유 */
    private final String reasonComment;
    private final String processScreenLink;
}
