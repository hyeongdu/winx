package com.lge.winx.biz.measure.approval.application.dto;

import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class MeasureApprovalSaveCommand {
    private final Long id;
    private final Long nodeMeasureId;
    private final String approvalTypeCode;
    private final String approvalStatusCode;
    /** 승인 요청 당시 Level 코드 (measure_level.code) */
    private final String measureLevelCode;
    private final String requesterId;
    private final LocalDateTime requestDate;
    private final String comment;
    /** 재승인 요청 횟수 (동일 measure·from 레벨 기준 기존 요청 건수, 0부터) */
    private final Integer requestCount;
    private final String regId;
    private final LocalDateTime regDtm;
    private final String updId;
    private final LocalDateTime updDtm;
}
