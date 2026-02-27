package com.lge.winx.biz.measure.approval.application.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Measure별 권한이관 승인 정보 (목록 조회용).
 * <p>
 * businessId, 권한이관코드(02), measureOwner 파라미터로 조회.
 * measureOwner가 null이면 필터 없이 해당 measure들의 승인 정보 반환.
 * </p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MeasureOwnerTransferApprovalItemDto {

    private Long measureId;
    private Long approvalId;
    private String approvalStatusCode;
    private String approvalStatusName;
    /** 권한이관 요청(00) 상태 여부 */
    private boolean requestPending;
}
