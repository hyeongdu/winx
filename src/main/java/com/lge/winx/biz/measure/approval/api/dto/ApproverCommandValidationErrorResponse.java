package com.lge.winx.biz.measure.approval.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 승인/반려 일괄 처리 시 건별 결과 (성공/실패 포함).
 * approvalId, nodeMeasureId, nodeMeasureTrackingId, 성공 여부.
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "건별 처리 결과 (approvalId, nodeMeasureId, nodeMeasureTrackingId, success)")
public class ApproverCommandValidationErrorResponse {

    @Schema(description = "승인 요청 ID (measure_approval.id)")
    private Long approvalId;

    @Schema(description = "Measure ID (node_measure.id)")
    private Long nodeMeasureId;

    @Schema(description = "Tracking ID (node_measure.tracking_id)")
    private String nodeMeasureTrackingId;

    @Schema(description = "성공 여부")
    private boolean success;
}
