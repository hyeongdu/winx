package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.account.access.application.UserBusinessRoleResolver;
import com.lge.winx.biz.measure.approval.api.dto.ApproverCommandRequest;
import com.lge.winx.biz.measure.approval.api.dto.ApproverCommandValidationErrorResponse;
import com.lge.winx.biz.measure.approval.application.component.ApprovalHistoryLogRecorder;
import com.lge.winx.biz.measure.approval.application.component.ApprovalMyApprovalsSystemLogRecorder;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalOwnerTransferRejectUseCase;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalCommandPort;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalLevelUpQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApproval;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApprover;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.common.enums.ComApprovalApproverStatusCode;
import com.lge.winx.common.enums.ComApprovalLogTypeCode;
import com.lge.winx.common.enums.ComApprovalStatusCode;
import com.lge.winx.common.enums.ComApprovalTypeCode;
import com.lge.winx.common.enums.ComMeasureLogTargetCode;
import com.lge.winx.common.enums.MeasureLogTypeCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 권한이관 반려 UseCase 구현.
 * 검증(승인 건 존재·PERMISSION_TRANSFER 타입·REQUEST 상태·해당 measure의 business의 admin/PMO만 반려 가능)을 먼저 모두 수행한 뒤,
 * 전건 통과 시 approver → approval → approval history + measure_log 순으로 처리. 반려는 재검토(RE_REVIEW)와 동일.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class MeasureApprovalOwnerTransferRejectCommandService implements MeasureApprovalOwnerTransferRejectUseCase {

    private final MeasureApprovalApproverCommandService approverCommandService;
    private final MeasureApprovalCommandPort measureApprovalCommandPort;
    private final ApprovalHistoryLogRecorder approvalHistoryLogRecorder;
    private final ApprovalMyApprovalsSystemLogRecorder approvalMyApprovalsSystemLogRecorder;
    private final MeasureApprovalLevelUpQueryPort levelUpQueryPort;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final UserBusinessRoleResolver userBusinessRoleResolver;

    @Override
    public List<ApproverCommandValidationErrorResponse> execute(ApproverCommandRequest request) {
        Long actualApproverIdLong = ContextInfoUtil.getContextMemberNoToLong();
        List<ApproverCommandValidationErrorResponse> validationErrors = new ArrayList<>();
        List<Long> passedApprovalIds = new ArrayList<>();
        for (Long approvalId : request.getApprovalIdList()) {
            try {
                validateOwnerTransferReject(approvalId, actualApproverIdLong);
                passedApprovalIds.add(approvalId);
            } catch (Exception e) {
                validationErrors.add(approverCommandService.toValidationErrorResponse(approvalId));
                log.warn("권한이관 반려 검증 실패 approvalId={} cause={}", approvalId, e.getMessage());
            }
        }

        if (validationErrors.isEmpty()) {
            for (Long approvalId : passedApprovalIds) {
                processOwnerTransferReject(approvalId, actualApproverIdLong, request.getComment());
            }
        }

        return validationErrors;
    }

    /**
     * 권한이관 반려 처리: measure_approver 반려(RE_REVIEW) → measure_approval 반려(RE_REVIEW) → measure_approval_history + measure_log (TRANSFER_RE_REVIEW).
     */
    private void processOwnerTransferReject(Long approvalId, Long actualApproverIdLong, String comment) {
        MeasureApproval approval = levelUpQueryPort.findApprovalById(approvalId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_NOT_FOUND));
        MeasureApprover currentApprover = levelUpQueryPort.findCurrentRequestApproverByMeasureApprovalId(approvalId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_NOT_IN_REQUEST_STATUS));
        Long nodeMeasureId = approval.getNodeMeasureId();
        if (nodeMeasureId == null) {
            throw new CustomApiException(BaseErrorCode.APPROVAL_MEASURE_NOT_FOUND);
        }
        String measureLevelCodeAtLog = approval.getMeasureLevelCode();

        measureApprovalCommandPort.updateApproverAsRejected(currentApprover.getId(), actualApproverIdLong);
        measureApprovalCommandPort.updateApprovalAsRejected(approvalId);
        approvalHistoryLogRecorder.recordHistoryAndLog(
                approvalId, currentApprover.getId(), nodeMeasureId,
                ComApprovalTypeCode.AUTHORITY_TRANSFER.getCode(), ComApprovalLogTypeCode.RE_REVIEW.getCode(),
                measureLevelCodeAtLog, ComMeasureLogTargetCode.APPROVAL.getCode(),
                MeasureLogTypeCode.TRANSFER_RE_REVIEW.getCode(), comment);
        nodeMeasureQueryPort.findById(nodeMeasureId)
                .ifPresent(approvalMyApprovalsSystemLogRecorder::recordRecheckAuthorityTransfer);
    }

    /**
     * 권한이관 반려 검증: 승인 건 존재·PERMISSION_TRANSFER 타입·REQUEST 상태·approver 요청(REQUEST) 상태·해당 measure의 business의 admin 또는 PMO만 반려 가능.
     */
    private void validateOwnerTransferReject(Long approvalId, Long actualApproverIdLong) {
        MeasureApproval approval = levelUpQueryPort.findApprovalById(approvalId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_NOT_FOUND));
        if (!ComApprovalTypeCode.AUTHORITY_TRANSFER.getCode().equals(approval.getApprovalTypeCode())) {
            throw new CustomApiException(BaseErrorCode.APPROVAL_NOT_IN_REQUEST_STATUS);
        }
        if (!ComApprovalStatusCode.REQUEST.getCode().equals(approval.getApprovalStatusCode())) {
            throw new CustomApiException(BaseErrorCode.APPROVAL_ALREADY_DECIDED);
        }
        MeasureApprover currentApprover = levelUpQueryPort.findCurrentRequestApproverByMeasureApprovalId(approvalId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_NOT_IN_REQUEST_STATUS));
        if (!ComApprovalApproverStatusCode.REQUEST.getCode().equals(currentApprover.getApprovalApproverStatusCode())) {
            log.error("권한이관 반려 불가: approver가 요청 상태가 아님 approvalId={} measureApproverId={} status={}",
                    approvalId, currentApprover.getId(), currentApprover.getApprovalApproverStatusCode());
            throw new CustomApiException(BaseErrorCode.APPROVAL_NOT_IN_REQUEST_STATUS);
        }
        Long nodeMeasureId = approval.getNodeMeasureId();
        if (nodeMeasureId == null) {
            throw new CustomApiException(BaseErrorCode.APPROVAL_MEASURE_NOT_FOUND);
        }
        var measure = nodeMeasureQueryPort.findById(nodeMeasureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_MEASURE_NOT_FOUND));
        if (measure.getNodeBusinessId() == null) {
            throw new CustomApiException(BaseErrorCode.APPROVAL_MEASURE_NOT_FOUND);
        }
        if (!userBusinessRoleResolver.isPmoOrAdmin(actualApproverIdLong, measure.getNodeBusinessId())) {
            throw new CustomApiException(BaseErrorCode.APPROVAL_UNAUTHORIZED_APPROVER);
        }
    }
}
