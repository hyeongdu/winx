package com.lge.winx.biz.measure.approval.application.port;

/**
 * 사업·연도 기준으로 로그인 사용자가 승인 대상자(요청 상태)인 건수를 조회하는 UseCase.
 * <p>
 * context 사용자가 해당 사업(nodeBusinessId)에 속한지 검증한 뒤,
 * 해당 연도·사업에 속한 measure의 승인 기록 중 요청(REQUEST) 상태이고
 * 현재 사용자가 승인 대상자(measure_approver 요청 상태)인 건의 개수를 반환한다.
 * </p>
 */
public interface MeasureApprovalCountForApproverUseCase {

    /**
     * 해당 사업·연도에 속한 measure 중, 승인 요청(REQUEST) 상태이고
     * 로그인 사용자가 승인 대상자(approver, 요청 상태)인 건수를 반환.
     *
     * @param nodeBusinessId 사업 ID (필수)
     * @param year           연도 (필수, measure의 startYear~endYear에 포함되는 measure 대상)
     * @return 위 조건을 만족하는 승인 건 수 (0 이상)
     */
    long myApprovalCount(Long nodeBusinessId, Integer year);
}
