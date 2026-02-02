package com.lge.winx.biz.measure.approval.application.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 승인자(measure_approver) 정보 중 역할 해석에 필요한 최소 정보 (Persistence → Application).
 * 서비스에서 approval_order + toLevelCode로 MeasureApproverRole 조회 시 사용.
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class ApproverInfoDto {
    private Long id;
    private Integer approvalOrder;
}
