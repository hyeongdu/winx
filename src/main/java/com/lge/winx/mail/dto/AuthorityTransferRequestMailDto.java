package com.lge.winx.mail.dto;

import lombok.Builder;
import lombok.Getter;

/** 권한 이관 승인 요청 메일 (4.1: To=PMO, CC=Controller·ML). */
@Getter
@Builder
public class AuthorityTransferRequestMailDto {

    private final String measureName;
    private final String measureTrackingId;
    /** 이관 대상(Measure Owner 후보) 표시명 */
    private final String transferTargetName;
    private final String transferReasonComment;
    private final String myApprovalsLink;
}
