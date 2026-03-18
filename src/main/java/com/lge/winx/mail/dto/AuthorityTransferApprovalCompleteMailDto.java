package com.lge.winx.mail.dto;

import lombok.Builder;
import lombok.Getter;

/** 권한 이관 승인 완료 메일 (4.2). */
@Getter
@Builder
public class AuthorityTransferApprovalCompleteMailDto {

    private final String measureName;
    private final String measureTrackingId;
    /** 변경 후 Owner 표시명 */
    private final String newOwnerName;
    private final String processScreenLink;
}
