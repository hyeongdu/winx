package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.biz.measure.approval.api.dto.ApproverCommandRequest;
import com.lge.winx.biz.measure.approval.api.dto.ApproverCommandValidationErrorResponse;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalLevelUpRejectUseCase;
import com.lge.winx.biz.measure.approval.application.dto.NodeMeasureDto;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalLevelUpQueryPort;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureLevelCodeQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApproval;
import com.lge.winx.common.enums.ComApprovalStatusCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 레벨상향 반려 UseCase 구현. 레벨상향 반려 검증·처리 로직 보유. */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class MeasureApprovalLevelUpRejectCommandService implements MeasureApprovalLevelUpRejectUseCase {

    private final MeasureApprovalLevelUpQueryPort levelUpQueryPort;
    private final MeasureLevelCodeQueryPort measureLevelCodeQueryPort;

    @Override
    public List<ApproverCommandValidationErrorResponse> execute(ApproverCommandRequest request) {
        String userId = ContextInfoUtil.getContextUser().id();
        List<ApproverCommandValidationErrorResponse> validationErrors = new ArrayList<>();
        for (Long approvalId : request.getApprovalIdList()) {
            try {
                processRejectLevelUp(approvalId, userId);
            } catch (Exception e) {
                validationErrors.add(toValidationErrorResponse(approvalId));
                log.warn("레벨상향 반려 검증/처리 실패 approvalId={} cause={}", approvalId, e.getMessage());
            }
        }
        return validationErrors;
    }

    private void processRejectLevelUp(Long approvalId, String approverId) {
        MeasureApproval approval = levelUpQueryPort.findApprovalById(approvalId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_NOT_FOUND));
        if (!ComApprovalStatusCode.REQUEST.getCode().equals(approval.getApprovalStatusCode())) {
            log.error("반려 불가: 이미 처리된 건(이중 결정 방지) approvalId={} status={}", approvalId, approval.getApprovalStatusCode());
            throw new CustomApiException(BaseErrorCode.APPROVAL_ALREADY_DECIDED);
        }
        // TODO: 레벨별 분기 후 반려 처리 (measure_approver/measure_approval 상태 변경, history/log 등)
        log.debug("rejectLevelUp approvalId={} approverId={}", approvalId, approverId);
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
