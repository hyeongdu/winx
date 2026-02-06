package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.biz.measure.approval.api.dto.ApproverCommandRequest;
import com.lge.winx.common.enums.ComApprovalTypeCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 승인자 승인/반려 공통 처리 Service (ApproverCommand).
 * transfer / drop 공통 로직만 보유. level-up 전용 로직은 {@link MeasureApprovalLevelUpApproveCommandService},
 * {@link MeasureApprovalLevelUpRejectCommandService}에서 처리.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class MeasureApprovalApproverCommandService {

    /** DROP 승인 (공통 로직). {@link MeasureApprovalDropApproveCommandService}에서 위임 호출. */
    public void approveDrop(ApproverCommandRequest request) {
        String userId = ContextInfoUtil.getContextUser().id();
        for (Long approvalId : request.getApprovalIdList()) {
            processApprove(approvalId, userId, ComApprovalTypeCode.DROP.getCode());
        }
    }

    /** DROP 반려 (공통 로직). */
    public void rejectDrop(ApproverCommandRequest request) {
        String userId = ContextInfoUtil.getContextUser().id();
        for (Long approvalId : request.getApprovalIdList()) {
            processReject(approvalId, userId, ComApprovalTypeCode.DROP.getCode());
        }
    }

    /** 권한이관 승인 (공통 로직). */
    public void approveOwnerTransfer(ApproverCommandRequest request) {
        String userId = ContextInfoUtil.getContextUser().id();
        for (Long approvalId : request.getApprovalIdList()) {
            processApprove(approvalId, userId, ComApprovalTypeCode.PERMISSION_TRANSFER.getCode());
        }
    }

    /** 권한이관 반려 (공통 로직). */
    public void rejectOwnerTransfer(ApproverCommandRequest request) {
        String userId = ContextInfoUtil.getContextUser().id();
        for (Long approvalId : request.getApprovalIdList()) {
            processReject(approvalId, userId, ComApprovalTypeCode.PERMISSION_TRANSFER.getCode());
        }
    }

    private void processApprove(Long approvalId, String userId, String approvalType) {
        // TODO: measure_approver 상태 변경, measure_approval 상태 변경, measure_approval_history INSERT
        log.debug("approve approvalId={} approverId={} type={}", approvalId, userId, approvalType);
    }

    private void processReject(Long approvalId, String userId, String approvalType) {
        // TODO: measure_approver 상태 변경, measure_approval 상태 변경, measure_approval_history INSERT
        log.debug("reject approvalId={} approverId={} type={}", approvalId, userId, approvalType);
    }
}
