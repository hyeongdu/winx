package com.lge.winx.mail.dto;

import lombok.Builder;
import lombok.Getter;

/** 레벨 상향 순차 승인 중 선행 승인 취소 시 Owner 통지 메일. */
@Getter
@Builder
public class LevelUpApprovalCanceledMailDto {

    private final String recipientName;
    private final String measureTitle;
    private final String trackingId;
    private final String levelName;
    /** 취소 사유(있으면 표시) */
    private final String reasonComment;
    private final String processScreenLink;
}
