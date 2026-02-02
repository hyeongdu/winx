package com.lge.winx.biz.measure.approval.application.dto;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * measure별 현재 승인 요청 상태 조회 결과.
 * 각 measure의 단계에서 승인 요청이 있는지, 있다면 어떤 상태인지.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MeasureApprovalStatusDto {

    private Long nodeMeasureId;
    private Long measureApprovalId;
    private String approvalStatusCode;
    private String fromMeasureLevelCode;
    private String toMeasureLevelCode;
    private LocalDateTime requestDate;
}
