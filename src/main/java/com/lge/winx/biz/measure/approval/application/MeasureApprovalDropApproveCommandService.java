package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.account.access.application.UserBusinessRoleResolver;
import com.lge.winx.biz.alarm.application.dto.DropApprovalAlarmNotifyCommand;
import com.lge.winx.biz.alarm.application.port.DropApprovalAlarmNotifyUseCase;
import com.lge.winx.biz.measure.approval.api.dto.ApproverCommandRequest;
import com.lge.winx.biz.measure.approval.api.dto.ApproverCommandValidationErrorResponse;
import com.lge.winx.biz.measure.approval.application.component.ApprovalHistoryLogRecorder;
import com.lge.winx.biz.measure.approval.application.component.ApprovalMyApprovalsSystemLogRecorder;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalDropApproveUseCase;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalCommandPort;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalLevelUpQueryPort;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureStatusChangeUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApproval;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApprover;
import com.lge.winx.common.enums.ComApprovalApproverStatusCode;
import com.lge.winx.common.enums.ComApprovalLogTypeCode;
import com.lge.winx.common.enums.ComApprovalStatusCode;
import com.lge.winx.common.enums.ComApprovalTypeCode;
import com.lge.winx.common.enums.ComMeasureLogTargetCode;
import com.lge.winx.common.enums.ComMeasureStatusCode;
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
 * DROP 승인 UseCase 구현.
 * 검증(승인 건 존재·DROP 타입·REQUEST 상태·해당 measure의 business의 admin/PMO만 승인 가능)을 먼저 모두 수행한 뒤,
 * 전건 통과 시 approver → approval → approval history → node_measure(status=DROP) 순으로 처리.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class MeasureApprovalDropApproveCommandService implements MeasureApprovalDropApproveUseCase {

    private final MeasureApprovalApproverCommandService approverCommandService;
    private final MeasureApprovalCommandPort measureApprovalCommandPort;
    private final ApprovalHistoryLogRecorder approvalHistoryLogRecorder;
    private final ApprovalMyApprovalsSystemLogRecorder approvalMyApprovalsSystemLogRecorder;
    private final MeasureApprovalLevelUpQueryPort levelUpQueryPort;
    private final MeasureStatusChangeUseCase measureStatusChangeUseCase;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final UserBusinessRoleResolver userBusinessRoleResolver;
    private final DropApprovalAlarmNotifyUseCase dropApprovalAlarmNotifyUseCase;

    @Override
    public List<ApproverCommandValidationErrorResponse> execute(ApproverCommandRequest request) {
        Long actualApproverIdLong = ContextInfoUtil.getContextMemberNoToLong();
        List<ApproverCommandValidationErrorResponse> validationErrors = new ArrayList<>();
        List<Long> passedApprovalIds = new ArrayList<>();
        // 검증 진행
        for (Long approvalId : request.getApprovalIdList()) {
            try {
                validateDropApproval(approvalId, actualApproverIdLong);
                passedApprovalIds.add(approvalId);
            } catch (Exception e) {
                validationErrors.add(approverCommandService.toValidationErrorResponse(approvalId));
                log.warn("DROP 승인 검증 실패 approvalId={} cause={}", approvalId, e.getMessage());
            }
        }

        // measure drop process: approver → approval → approval history → node_measure(status=DROP)
        if (validationErrors.isEmpty()) {
            for (Long approvalId : passedApprovalIds) {
                processDropApprove(approvalId, actualApproverIdLong);
            }
        }

        return validationErrors;
    }

    /**
     * DROP 승인 처리: measure_approver 승인 처리 → measure_approval 승인 완료 → measure_approval_history + measure_log 기록 → node_measure.measure_status_code = DROP.
     */
    private void processDropApprove(Long approvalId, Long actualApproverIdLong) {
        MeasureApproval approval = levelUpQueryPort.findApprovalById(approvalId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_NOT_FOUND));
        MeasureApprover currentApprover = levelUpQueryPort.findCurrentRequestApproverByMeasureApprovalId(approvalId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_NOT_IN_REQUEST_STATUS));
        Long nodeMeasureId = approval.getNodeMeasureId();
        if (nodeMeasureId == null) {
            throw new CustomApiException(BaseErrorCode.APPROVAL_MEASURE_NOT_FOUND);
        }
        String measureLevelCodeAtLog = approval.getMeasureLevelCode();

        // 1. measure_approver 상태 변경 (APPROVED, approved_date, actual_approver_id)
        measureApprovalCommandPort.updateApproverAsApproved(currentApprover.getId(), actualApproverIdLong);
        // 2. measure_approval 상태 변경 (approval_status_code=APPROVED, approved_date)
        measureApprovalCommandPort.updateApprovalAsApproved(approvalId);
        // 3. measure_approval_history INSERT + measure_log (DROP 승인)
        approvalHistoryLogRecorder.recordHistoryAndLog(
                approvalId, currentApprover.getId(), nodeMeasureId,
                ComApprovalTypeCode.DROP.getCode(), ComApprovalLogTypeCode.APPROVED.getCode(),
                measureLevelCodeAtLog, ComMeasureLogTargetCode.APPROVAL.getCode(),
                MeasureLogTypeCode.DROP_APPROVED.getCode(), null);
        // 4. node_measure.measure_status_code = DROP + node_measure_history 스냅샷 적재
        measureStatusChangeUseCase.changeStatus(nodeMeasureId, ComMeasureStatusCode.DROP.getCode());
        nodeMeasureQueryPort.findById(nodeMeasureId).ifPresent(m -> {
            approvalMyApprovalsSystemLogRecorder.recordApproveDrop(m, measureLevelCodeAtLog);
            notifyDropApprovalAlarm(m);
        });
    }

    /**
     * DROP 승인 완료 시 Measure Owner에게 알림 적재.
     * (Measure Owner가 없으면 알림은 생략)
     */
    private void notifyDropApprovalAlarm(NodeMeasure measure) {
        Long ownerId = measure.getMeasureOwnerId();
        if (ownerId == null) {
            log.warn("DROP 승인 완료 알림 생략: Measure Owner 없음 measureId={}", measure.getId());
            return;
        }

        dropApprovalAlarmNotifyUseCase.notify(DropApprovalAlarmNotifyCommand.builder()
                .nodeBusinessId(measure.getNodeBusinessId())
                .nodeMeasureId(measure.getId())
                .measureTrackingId(measure.getTrackingId())
                .measureName(measure.getName())
                .receiverMeasureOwnerId(String.valueOf(ownerId))
                .build());
    }

    /**
     * DROP 승인 검증: 승인 건 존재·DROP 타입·REQUEST 상태·approver 요청(REQUEST) 상태·해당 measure의 business의 admin 또는 PMO만 수락 가능.
     */
    private void validateDropApproval(Long approvalId, Long actualApproverIdLong) {
        MeasureApproval approval = levelUpQueryPort.findApprovalById(approvalId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_NOT_FOUND));
        if (!ComApprovalTypeCode.DROP.getCode().equals(approval.getApprovalTypeCode())) {
            throw new CustomApiException(BaseErrorCode.APPROVAL_NOT_IN_REQUEST_STATUS);
        }
        if (!ComApprovalStatusCode.REQUEST.getCode().equals(approval.getApprovalStatusCode())) {
            throw new CustomApiException(BaseErrorCode.APPROVAL_ALREADY_DECIDED);
        }
        MeasureApprover currentApprover = levelUpQueryPort.findCurrentRequestApproverByMeasureApprovalId(approvalId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_NOT_IN_REQUEST_STATUS));
        if (!ComApprovalApproverStatusCode.REQUEST.getCode().equals(currentApprover.getApprovalApproverStatusCode())) {
            log.error("DROP 승인 불가: approver가 요청 상태가 아님 approvalId={} measureApproverId={} status={}",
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
