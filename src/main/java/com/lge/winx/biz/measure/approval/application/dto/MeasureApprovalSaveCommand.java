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
    private final String requesterId;
    private final LocalDateTime requestDate;
    private final String comment;
    private final String regId;
    private final LocalDateTime regDtm;
    private final String updId;
    private final LocalDateTime updDtm;
}
