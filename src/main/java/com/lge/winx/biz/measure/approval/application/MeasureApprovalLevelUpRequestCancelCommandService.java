package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.account.access.application.UserBusinessRoleResolver;
import com.lge.winx.account.util.UserIdParseUtil;
import com.lge.winx.biz.measure.approval.api.dto.RequestCancelRequest;
import com.lge.winx.biz.measure.approval.application.component.ApprovalHistoryLogRecorder;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalLevelUpRequestCancelUseCase;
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
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 레벨상향 승인 요청 취소 UseCase 구현.
 * 0번째 승인자(approval_order=1)가 REQUEST 상태일 때만 취소 가능.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class MeasureApprovalLevelUpRequestCancelCommandService implements MeasureApprovalLevelUpRequestCancelUseCase {

    private final MeasureApprovalLevelUpQueryPort levelUpQueryPort;
    private final MeasureApprovalCommandPort measureApprovalCommandPort;
    private final ApprovalHistoryLogRecorder approvalHistoryLogRecorder;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final ProcessRequestCancelSystemLogUseCase processRequestCancelSystemLogUseCase;
    private final UserBusinessRoleResolver userBusinessRoleResolver;

    private String safePreview(String value, int maxLen) {
        if (value == null) {
            return null;
        }
        if (value.length() <= maxLen) {
            return value;
        }
        return value.substring(0, maxLen);
    }

    @Override
    public void execute(RequestCancelRequest request) {
        Long approvalId = request.getApprovalId();
        String comment = request.getComment();
        Long currentUserId = ContextInfoUtil.getContextMemberNoToLong();
        log.info(
                "APPROVAL_CANCEL_SERVICE action=MEASURE_LEVEL_UP_CANCEL stage=START approvalId={} requesterId={} commentPreview={}",
                approvalId, currentUserId, safePreview(comment, 30));

        // 승인 건 조회 및 존재 여부 검증
        MeasureApproval approval = levelUpQueryPort.findApprovalById(approvalId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_NOT_FOUND));
        // 레벨상향(LEVEL_UP) 타입이 아니면 취소 불가
        if (!ComApprovalTypeCode.LEVEL_UP.getCode().equals(approval.getApprovalTypeCode())) {
            throw new CustomApiException(BaseErrorCode.APPROVAL_NOT_IN_REQUEST_STATUS);
        }
        // 이미 결정된 건(승인/반려/취소 등)은 요청 취소 불가
        if (!ComApprovalStatusCode.REQUEST.getCode().equals(approval.getApprovalStatusCode())) {
            throw new CustomApiException(BaseErrorCode.APPROVAL_ALREADY_DECIDED);
        }

        // 0번째 승인자(approval_order=1)가 REQUEST 상태인지 검증 — 조건 충족 시 해당 approver 반환
        MeasureApprover firstApprover = getFirstApproverInRequest(approvalId);
        validateRequestCancelPermission(approval);

        // measure_approval을 요청 취소(02) 상태로 갱신, request_cancelled_date 설정
        measureApprovalCommandPort.updateApprovalAsRequestCancelled(approvalId);
        // 해당 approval의 REQUEST(00) 상태 approver를 04(REQUEST_CANCELLED)로 변경 (승인자에게 노출 안 됨)
        measureApprovalCommandPort.updateApproversAsRequestCancelled(approvalId);

        // 이력/로그 기록용: measure_level_code 없으면 에러
        Long nodeMeasureId = approval.getNodeMeasureId();
        String measureLevelCode = approval.getMeasureLevelCode();
        if (measureLevelCode == null || measureLevelCode.isBlank()) {
            throw new CustomApiException(BaseErrorCode.APPROVAL_NOT_IN_REQUEST_STATUS);
        }
        // measure_approval_history + measure_log 기록 (요청 취소 이력, 레벨상향 요청 취소 로그)
        approvalHistoryLogRecorder.recordHistoryAndLog(
                approvalId,
                firstApprover.getId(),
                nodeMeasureId,
                ComApprovalTypeCode.LEVEL_UP.getCode(),
                ComApprovalLogTypeCode.CANCELLED.getCode(),
                measureLevelCode,
                ComMeasureLogTargetCode.APPROVAL.getCode(),
                MeasureLogTypeCode.LEVEL_UP_REQUEST_CANCELLED.getCode(),
                comment);

        // 요청 취소 SysLog: "ILn 레벨상향 요청 취소"
        Long nodeBusinessId = nodeMeasureQueryPort.findById(nodeMeasureId)
                .map(m -> m.getNodeBusinessId())
                .orElse(null);
        if (nodeBusinessId != null) {
            processRequestCancelSystemLogUseCase.save(
                    MeasureLevelCode.fromCode(measureLevelCode),
                    ApprovalRequestTypeCode.LEVEL_UP,
                    nodeBusinessId,
                    nodeMeasureId);
        }
        log.info(
                "APPROVAL_CANCEL_SERVICE action=MEASURE_LEVEL_UP_CANCEL stage=END approvalId={} nodeMeasureId={} nodeBusinessId={} requesterId={}",
                approvalId, nodeMeasureId, nodeBusinessId, currentUserId);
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

    /**
     * 해당 승인 건의 0번째 승인자(approval_order=1)가 REQUEST 상태인지 검증 후 반환.
     * 없거나, 상태가 REQUEST가 아니면 예외.
     */
    private MeasureApprover getFirstApproverInRequest(Long approvalId) {
        List<MeasureApprover> approvers = levelUpQueryPort.findApproversByMeasureApprovalIdOrderByApprovalOrderAsc(approvalId);
        // approval_order=1 인 첫 번째 승인자
        MeasureApprover first = approvers.stream()
                .filter(a -> a.getApprovalOrder() != null && a.getApprovalOrder() == 1)
                .findFirst()
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_NOT_IN_REQUEST_STATUS));
        // 0번째 승인자가 REQUEST 상태일 때만 요청 취소 가능
        if (!ComApprovalApproverStatusCode.REQUEST.getCode().equals(first.getApprovalApproverStatusCode())) {
            throw new CustomApiException(BaseErrorCode.APPROVAL_NOT_IN_REQUEST_STATUS);
        }
        return first;
    }
}
