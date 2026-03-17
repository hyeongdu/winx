package com.lge.winx.biz.measure.approval.application.dto;

import lombok.Builder;
import lombok.Getter;

/**
 * 일배치 메일/알림 발송을 위한 승인 요청 요약 정보.
 */
@Getter
@Builder
public class PendingApprovalItem {

    private final Long measureApprovalId;
    private final Long nodeMeasureId;
    private final Long nodeBusinessId;
    private final String measureTrackingId;
    private final String measureName;
    private final String approvalTypeCode;
    private final String requesterId;
    private final Long currentApproverUserId;
}

