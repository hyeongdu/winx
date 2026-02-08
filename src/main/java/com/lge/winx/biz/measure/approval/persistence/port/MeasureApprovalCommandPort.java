package com.lge.winx.biz.measure.approval.persistence.port;

import com.lge.winx.biz.measure.approval.application.dto.MeasureApprovalSaveCommand;

public interface MeasureApprovalCommandPort {

    /**
     * 승인 요청 생성 (measure_approval INSERT)
     *
     * @return measure_approval.id
     */
    Long create(MeasureApprovalSaveCommand command);

    /**
     * 레벨 상향 승인 상세 생성 (measure_level_approval INSERT)
     */
    void createLevelApprovalDetail(Long measureApprovalId, String fromMeasureLevelCode, String toMeasureLevelCode);

    /**
     * 권한 이관 승인 상세 생성 (measure_owner_transfer_approval INSERT)
     */
    void createOwnerTransferDetail(Long measureApprovalId, Long fromOwnerId, Long toOwnerId, String transferReason);

    /**
     * 폐기(Drop) 승인 상세 생성 (measure_drop_approval INSERT)
     */
    void createDropDetail(Long measureApprovalId, String dropReason);

    /**
     * 승인자 등록 (measure_approver) 
     *
     * @return measure_approver.id
     */
    Long saveApproverForRequest(Long measureApprovalId, Long approverId, int approvalOrder);

    /**
     * 승인 요청 이력 등록 (measure_approval_history)
     *
     * @param comment approval/approver 관련 코멘트 (nullable)
     * @return measure_approval_history.id
     */
    Long saveApprovalHistoryForRequest(Long measureApprovalId, Long measureApproverId, Long nodeMeasureId,
            String approvalTypeCode, String approvalLogTypeCode, String comment);

    /**
     * 승인자 승인 처리 (measure_approver update: status=APPROVED, approved_date, actual_approver_id)
     */
    void updateApproverAsApproved(Long measureApproverId, Long actualApproverId);

    /**
     * 승인 요청 최종 승인 처리 (measure_approval update: approval_status_code=APPROVED, approved_date)
     */
    void updateApprovalAsApproved(Long measureApprovalId);

    /**
     * 승인자 반려 처리 (measure_approver update: status=RE_REVIEW, rejected_date, actual_approver_id). 반려는 재검토와 동일.
     */
    void updateApproverAsRejected(Long measureApproverId, Long actualApproverId);

    /**
     * 승인 요청 반려 처리 (measure_approval update: approval_status_code=RE_REVIEW, rejected_date). 반려는 재검토와 동일.
     */
    void updateApprovalAsRejected(Long measureApprovalId);
}
