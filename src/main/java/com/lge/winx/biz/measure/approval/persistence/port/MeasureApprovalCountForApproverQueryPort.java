package com.lge.winx.biz.measure.approval.persistence.port;

/**
 * 승인 대상자(approver) 기준 건수 조회 Port.
 * <p>
 * 해당 사업·연도 내 measure의 승인 건 중, 요청(REQUEST) 상태이고
 * 주어진 사용자가 승인 대상자(measure_approver 요청 상태)인 건수를 반환.
 * </p>
 */
public interface MeasureApprovalCountForApproverQueryPort {

    /**
     * 해당 사업·연도 내 measure의 승인 건 중, 요청(REQUEST) 상태이고
     * 주어진 사용자가 승인 대상자(measure_approver 요청 상태)인 건수.
     *
     * @param businessId     사업 ID
     * @param year           연도 (measure의 startYear~endYear 포함)
     * @param approverUserId 승인 대상자 사용자 ID (member_no)
     * @return 건수 (0 이상)
     */
    long countPendingApprovalsForApprover(Long businessId, Integer year, Long approverUserId);
}
