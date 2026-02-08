package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.biz.measure.approval.api.dto.ApproverCommandRequest;
import com.lge.winx.biz.measure.approval.api.dto.ApproverCommandValidationErrorResponse;
import com.lge.winx.biz.measure.approval.application.dto.NodeMeasureDto;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalLevelUpQueryPort;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureLevelCodeQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApproval;
import com.lge.winx.common.enums.ComApprovalTypeCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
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

    private final MeasureApprovalLevelUpQueryPort levelUpQueryPort;
    private final MeasureLevelCodeQueryPort measureLevelCodeQueryPort;

    /** DROP 승인 (공통 로직). {@link MeasureApprovalDropApproveCommandService}에서 위임 호출. */
    public List<ApproverCommandValidationErrorResponse> approveDrop(ApproverCommandRequest request) {
        String userId = ContextInfoUtil.getContextUser().id();
        List<ApproverCommandValidationErrorResponse> validationErrors = new ArrayList<>();
        for (Long approvalId : request.getApprovalIdList()) {
            try {
                processApprove(approvalId, userId, ComApprovalTypeCode.DROP.getCode());
            } catch (Exception e) {
                validationErrors.add(toValidationErrorResponse(approvalId));
                log.warn("DROP 승인 검증/처리 실패 approvalId={} cause={}", approvalId, e.getMessage());
            }
        }
        return validationErrors;
    }

    /** DROP 반려 (공통 로직). */
    public List<ApproverCommandValidationErrorResponse> rejectDrop(ApproverCommandRequest request) {
        String userId = ContextInfoUtil.getContextUser().id();
        List<ApproverCommandValidationErrorResponse> validationErrors = new ArrayList<>();
        for (Long approvalId : request.getApprovalIdList()) {
            try {
                processReject(approvalId, userId, ComApprovalTypeCode.DROP.getCode());
            } catch (Exception e) {
                validationErrors.add(toValidationErrorResponse(approvalId));
                log.warn("DROP 반려 검증/처리 실패 approvalId={} cause={}", approvalId, e.getMessage());
            }
        }
        return validationErrors;
    }

    /** 권한이관 승인 (공통 로직). */
    public List<ApproverCommandValidationErrorResponse> approveOwnerTransfer(ApproverCommandRequest request) {
        String userId = ContextInfoUtil.getContextUser().id();
        List<ApproverCommandValidationErrorResponse> validationErrors = new ArrayList<>();
        for (Long approvalId : request.getApprovalIdList()) {
            try {
                processApprove(approvalId, userId, ComApprovalTypeCode.PERMISSION_TRANSFER.getCode());
            } catch (Exception e) {
                validationErrors.add(toValidationErrorResponse(approvalId));
                log.warn("권한이관 승인 검증/처리 실패 approvalId={} cause={}", approvalId, e.getMessage());
            }
        }
        return validationErrors;
    }

    /** 권한이관 반려 (공통 로직). */
    public List<ApproverCommandValidationErrorResponse> rejectOwnerTransfer(ApproverCommandRequest request) {
        String userId = ContextInfoUtil.getContextUser().id();
        List<ApproverCommandValidationErrorResponse> validationErrors = new ArrayList<>();
        for (Long approvalId : request.getApprovalIdList()) {
            try {
                processReject(approvalId, userId, ComApprovalTypeCode.PERMISSION_TRANSFER.getCode());
            } catch (Exception e) {
                validationErrors.add(toValidationErrorResponse(approvalId));
                log.warn("권한이관 반려 검증/처리 실패 approvalId={} cause={}", approvalId, e.getMessage());
            }
        }
        return validationErrors;
    }

    private void processApprove(Long approvalId, String userId, String approvalType) {
        // TODO: measure_approver 상태 변경, measure_approval 상태 변경, measure_approval_history INSERT
        log.debug("approve approvalId={} approverId={} type={}", approvalId, userId, approvalType);
    }

    private void processReject(Long approvalId, String userId, String approvalType) {
        // TODO: measure_approver 상태 변경, measure_approval 상태 변경, measure_approval_history INSERT
        log.debug("reject approvalId={} approverId={} type={}", approvalId, userId, approvalType);
    }

    private ApproverCommandValidationErrorResponse toValidationErrorResponse(Long approvalId) {
        Long nodeMeasureId = levelUpQueryPort.findApprovalById(approvalId)
                .map(MeasureApproval::getNodeMeasureId)
                .filter(Objects::nonNull)
                .orElse(null);
        String trackingId = nodeMeasureId != null
                ? measureLevelCodeQueryPort.getNodeMeasureById(nodeMeasureId)
                        .map(NodeMeasureDto::getTrackingId)
                        .orElse(null)
                : null;
        return new ApproverCommandValidationErrorResponse(approvalId, nodeMeasureId, trackingId, false);
    }
}
