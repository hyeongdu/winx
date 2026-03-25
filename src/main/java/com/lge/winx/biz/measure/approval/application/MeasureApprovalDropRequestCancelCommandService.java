package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.account.access.application.UserBusinessRoleResolver;
import com.lge.winx.account.util.UserIdParseUtil;
import com.lge.winx.biz.measure.approval.api.dto.RequestCancelRequest;
import com.lge.winx.biz.measure.approval.application.component.ApprovalHistoryLogRecorder;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalDropRequestCancelUseCase;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalCommandPort;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalLevelUpQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApproval;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApprover;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.syslog.application.enums.shared.ApprovalRequestTypeCode;
import com.lge.winx.biz.syslog.application.port.ProcessRequestCancelSystemLogUseCase;
import com.lge.winx.common.enums.ComApprovalApproverStatusCode;
import com.lge.winx.common.enums.ComApprovalLogTypeCode;
import com.lge.winx.common.enums.ComApprovalStatusCode;
import com.lge.winx.common.enums.ComApprovalTypeCode;
import com.lge.winx.common.enums.ComMeasureLogTargetCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.common.enums.MeasureLogTypeCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * DROP 승인 요청 취소 UseCase 구현.
 * 0번째 승인자(approval_order=1)가 REQUEST 상태일 때만 취소 가능.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class MeasureApprovalDropRequestCancelCommandService implements MeasureApprovalDropRequestCancelUseCase {

    private final MeasureApprovalLevelUpQueryPort levelUpQueryPort;
    private final MeasureApprovalCommandPort measureApprovalCommandPort;
    private final ApprovalHistoryLogRecorder approvalHistoryLogRecorder;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final ProcessRequestCancelSystemLogUseCase processRequestCancelSystemLogUseCase;
    private final UserBusinessRoleResolver userBusinessRoleResolver;

    @Override
    public void execute(RequestCancelRequest request) {
        Long approvalId = request.getApprovalId();
        String comment = request.getComment();

        MeasureApproval approval = levelUpQueryPort.findApprovalById(approvalId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_NOT_FOUND));
        if (!ComApprovalTypeCode.DROP.getCode().equals(approval.getApprovalTypeCode())) {
            throw new CustomApiException(BaseErrorCode.APPROVAL_NOT_IN_REQUEST_STATUS);
        }
        if (!ComApprovalStatusCode.REQUEST.getCode().equals(approval.getApprovalStatusCode())) {
            throw new CustomApiException(BaseErrorCode.APPROVAL_ALREADY_DECIDED);
        }

        MeasureApprover firstApprover = getFirstApproverInRequest(approvalId);
        validateRequestCancelPermission(approval);

        measureApprovalCommandPort.updateApprovalAsRequestCancelled(approvalId);
        measureApprovalCommandPort.updateApproversAsRequestCancelled(approvalId);

        Long nodeMeasureId = approval.getNodeMeasureId();
        String measureLevelCode = approval.getMeasureLevelCode() != null ? approval.getMeasureLevelCode() : "00";
        approvalHistoryLogRecorder.recordHistoryAndLog(
                approvalId,
                firstApprover.getId(),
                nodeMeasureId,
                ComApprovalTypeCode.DROP.getCode(),
                ComApprovalLogTypeCode.CANCELLED.getCode(),
                measureLevelCode,
                ComMeasureLogTargetCode.APPROVAL.getCode(),
                MeasureLogTypeCode.DROP_REQUEST_CANCELLED.getCode(),
                comment);

        // 요청 취소 SysLog: "ILn Drop 요청 취소"
        Long nodeBusinessId = nodeMeasureQueryPort.findById(nodeMeasureId)
                .map(m -> m.getNodeBusinessId())
                .orElse(null);
        if (nodeBusinessId != null) {
            processRequestCancelSystemLogUseCase.save(
                    MeasureLevelCode.fromCode(measureLevelCode),
                    ApprovalRequestTypeCode.DROP,
                    nodeBusinessId,
                    nodeMeasureId);
        }
    }

    /** 요청 취소 권한: approval의 requester_id 또는 해당 measure의 business PMO/Admin만 가능. */
    private void validateRequestCancelPermission(MeasureApproval approval) {
        Long currentUserId = ContextInfoUtil.getContextMemberNoToLong();
        Long nodeMeasureId = approval.getNodeMeasureId();
        Long nodeBusinessId = nodeMeasureId != null
                ? nodeMeasureQueryPort.findById(nodeMeasureId).map(m -> m.getNodeBusinessId()).orElse(null)
                : null;
        Long approvalRequesterId = UserIdParseUtil.parseLongOrNull(approval.getRequesterId());
        boolean isRequester = currentUserId != null
                && approvalRequesterId != null
                && currentUserId.equals(approvalRequesterId);
        boolean isPmoOrAdmin = userBusinessRoleResolver.isPmoOrAdmin(currentUserId, nodeBusinessId);
        if (!isRequester && !isPmoOrAdmin) {
            throw new CustomApiException(BaseErrorCode.APPROVAL_UNAUTHORIZED_APPROVER);
        }
    }

    private MeasureApprover getFirstApproverInRequest(Long approvalId) {
        List<MeasureApprover> approvers = levelUpQueryPort.findApproversByMeasureApprovalIdOrderByApprovalOrderAsc(approvalId);
        MeasureApprover first = approvers.stream()
                .filter(a -> a.getApprovalOrder() != null && a.getApprovalOrder() == 1)
                .findFirst()
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_NOT_IN_REQUEST_STATUS));
        if (!ComApprovalApproverStatusCode.REQUEST.getCode().equals(first.getApprovalApproverStatusCode())) {
            throw new CustomApiException(BaseErrorCode.APPROVAL_NOT_IN_REQUEST_STATUS);
        }
        return first;
    }
}
