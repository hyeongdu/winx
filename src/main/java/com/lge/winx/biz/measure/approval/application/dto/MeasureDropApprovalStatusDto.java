package com.lge.winx.biz.measure.approval.application.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 해당 measure에 대한 DROP 승인 요청 상태 조회 결과.
 * <p>
 * 1) 요청(REQUEST) 중인 건이 있으면 그 건의 정보 반환.
 * 2) 없으면 가장 마지막에 요청한 승인 건의 statusCode 반환.
 * </p>
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MeasureDropApprovalStatusDto {

    private Long nodeMeasureId;
    private Long measureApprovalId;
    private String approvalStatusCode;
}
