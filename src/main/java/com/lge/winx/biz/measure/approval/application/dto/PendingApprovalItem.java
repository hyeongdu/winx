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
    /** 레벨상향(LEVEL_UP)일 때만: measure_level_approval.to_measure_level_code (01~04) */
    private final String toMeasureLevelCode;
    private final String requesterId;
    private final Long currentApproverUserId;
}

