package com.lge.winx.biz.measure.approval.application.port;

/**
 * 승인자 승인/반려 처리 UseCase (ApproverCommand)
 */
public interface MeasureApprovalApproverCommandUseCase {

    void approve(Long approvalId, Long approverId);

    void reject(Long approvalId, Long approverId);
}
