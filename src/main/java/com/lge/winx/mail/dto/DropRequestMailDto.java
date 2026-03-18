package com.lge.winx.mail.dto;

import lombok.Builder;
import lombok.Getter;

/** Drop 승인 요청 메일 (3.1: Controller·ML·PMO 수신, My Approvals 링크). */
@Getter
@Builder
public class DropRequestMailDto {

    private final String measureName;
    /** 제목용 Measure ID (TRACKING ID) */
    private final String measureTrackingId;
    private final String dropReasonComment;
    private final String myApprovalsLink;
}
