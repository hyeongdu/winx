package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.biz.alarm.application.dto.RecheckRequestAlarmNotifyCommand;
import com.lge.winx.biz.alarm.application.port.RecheckRequestAlarmNotifyUseCase;
import com.lge.winx.biz.measure.approval.api.dto.ApproverCommandRequest;
import com.lge.winx.biz.measure.approval.api.dto.ApproverCommandValidationErrorResponse;
import com.lge.winx.biz.measure.approval.application.component.ApprovalHistoryLogRecorder;
import com.lge.winx.biz.measure.approval.application.component.ApprovalMyApprovalsSystemLogRecorder;
import com.lge.winx.biz.measure.approval.application.component.ApprovalRequestMailSender;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalLevelUpRejectUseCase;
import com.lge.winx.account.access.application.UserBusinessRoleResolver;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalCommandPort;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalLevelUpQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApproval;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApprover;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureLevelApproval;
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
    private final MeasureApprovalCommandPort measureApprovalCommandPort;
    private final ApprovalHistoryLogRecorder approvalHistoryLogRecorder;
    private final ApprovalMyApprovalsSystemLogRecorder approvalMyApprovalsSystemLogRecorder;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final UserBusinessRoleResolver userBusinessRoleResolver;
    /** 반려 = 재검토: Owner에게 재검토 요청 알림만 ({@link RecheckRequestAlarmNotifyUseCase}) */
    private final RecheckRequestAlarmNotifyUseCase recheckRequestAlarmNotifyUseCase;
    /** 2.3 재검토 요청 메일 */
    private final ApprovalRequestMailSender approvalRequestMailSender;

    /**
     * 레벨상향 반려 일괄 처리.
     * 1단계: 모든 approvalId에 대해 검증만 수행. 통과한 건 ID 수집, 실패 건은 에러 목록에 추가.
     * 2단계: 검증 실패가 없을 때만 반려 처리 수행.
     *
     * @return 검증 실패 건 목록 (approvalId, nodeMeasureId, trackingId, success=false). 성공 시 빈 리스트.
     */
    @Override
    public List<ApproverCommandValidationErrorResponse> execute(ApproverCommandRequest request) {
        String userId = ContextInfoUtil.getContextUser().id();
        Long actualApproverIdLong = ContextInfoUtil.getContextMemberNoToLong();
        String comment = request.getComment();
        List<ApproverCommandValidationErrorResponse> validationErrors = new ArrayList<>();
        List<Long> passedApprovalIds = new ArrayList<>();

        // 1단계: 검증만 모두 수행. 통과한 건은 passedApprovalIds에, 실패한 건은 validationErrors에 추가.
        for (Long approvalId : request.getApprovalIdList()) {
            try {
                validateForRejectLevelUp(approvalId, userId, actualApproverIdLong);
                passedApprovalIds.add(approvalId);
            } catch (Exception e) {
                validationErrors.add(toValidationErrorResponse(approvalId));
                log.warn("레벨상향 반려 검증 실패 approvalId={} cause={}", approvalId, e.getMessage());
            }
        }

        // 2단계: 검증 실패가 하나도 없을 때만 반려 처리 수행.
        if (validationErrors.isEmpty()) {
            for (Long approvalId : passedApprovalIds) {
                processRejectLevelUp(approvalId, userId, actualApproverIdLong, comment);
            }
        }

        return validationErrors;
    }

    /**
     * 반려 가능 여부만 검증 (데이터 변경 없음).
     * <ul>
     *   <li>approval: 존재, 상태=REQUEST(요청)</li>
     *   <li>approver: 현재 차례 승인자 존재, measure_approver.approval_approver_status_code=REQUEST(요청) 여부 추가 확인</li>
     *   <li>권한: 실제 요청자가 해당 차례 승인자이거나 해당 비즈니스 PMO/ADMIN</li>
     * </ul>
     */
    private void validateForRejectLevelUp(Long approvalId, String userId, Long actualApproverIdLong) {
        // approval 존재 및 요청(REQUEST) 상태 검증
        MeasureApproval approval = levelUpQueryPort.findApprovalById(approvalId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_NOT_FOUND));
        if (!ComApprovalStatusCode.REQUEST.getCode().equals(approval.getApprovalStatusCode())) {
            log.error("반려 불가: 이미 처리된 건(이중 결정 방지) approvalId={} status={}", approvalId, approval.getApprovalStatusCode());
            throw new CustomApiException(BaseErrorCode.APPROVAL_ALREADY_DECIDED);
        }

        // 현재 차례 승인자(measure_approver) 존재 및 요청(REQUEST) 상태 검증
        MeasureApprover currentApprover = levelUpQueryPort.findCurrentRequestApproverByMeasureApprovalId(approvalId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_NOT_IN_REQUEST_STATUS));
        if (!ComApprovalApproverStatusCode.REQUEST.getCode().equals(currentApprover.getApprovalApproverStatusCode())) {
            log.error("반려 불가: approver가 요청 상태가 아님 approvalId={} measureApproverId={} status={}",
                    approvalId, currentApprover.getId(), currentApprover.getApprovalApproverStatusCode());
            throw new CustomApiException(BaseErrorCode.APPROVAL_NOT_IN_REQUEST_STATUS);
        }

        // 반려 수행 권한: 해당 비즈니스 PMO/ADMIN 또는 현재 차례 승인자
        Long nodeBusinessId = approval.getNodeMeasureId() != null
                ? nodeMeasureQueryPort.findById(approval.getNodeMeasureId()).map(m -> m.getNodeBusinessId()).orElse(null)
                : null;
        boolean isPmoOrAdmin = userBusinessRoleResolver.isPmoOrAdmin(actualApproverIdLong, nodeBusinessId);
        boolean isCurrentApprover = actualApproverIdLong != null && actualApproverIdLong.equals(currentApprover.getApproverId());
        if (!isPmoOrAdmin && !isCurrentApprover) {
            log.error("반려 불가: 권한 없음 userId={} approvalId={} currentApproverId={}", userId, approvalId, currentApprover.getApproverId());
            throw new CustomApiException(BaseErrorCode.APPROVAL_UNAUTHORIZED_APPROVER);
        }
    }

    private void processRejectLevelUp(Long approvalId, String userId, Long actualApproverIdLong, String comment) {
        MeasureApproval approval = levelUpQueryPort.findApprovalById(approvalId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_NOT_FOUND));
        if (!ComApprovalStatusCode.REQUEST.getCode().equals(approval.getApprovalStatusCode())) {
            log.error("반려 불가: 이미 처리된 건(이중 결정 방지) approvalId={} status={}", approvalId, approval.getApprovalStatusCode());
            throw new CustomApiException(BaseErrorCode.APPROVAL_ALREADY_DECIDED);
        }
        MeasureApprover currentApprover = levelUpQueryPort.findCurrentRequestApproverByMeasureApprovalId(approvalId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_NOT_IN_REQUEST_STATUS));

        measureApprovalCommandPort.updateApproverAsRejected(currentApprover.getId(), actualApproverIdLong);
        measureApprovalCommandPort.updateApprovalAsRejected(approval.getId());

        approvalHistoryLogRecorder.recordHistoryAndLog(
                approval.getId(),
                currentApprover.getId(),
                approval.getNodeMeasureId(),
                ComApprovalTypeCode.LEVEL_UP.getCode(),
                ComApprovalLogTypeCode.RE_REVIEW.getCode(),
                approval.getMeasureLevelCode(),
                ComMeasureLogTargetCode.APPROVAL.getCode(),
                MeasureLogTypeCode.LEVEL_UP_RE_REVIEW.getCode(),
                comment);

        Long nmId = approval.getNodeMeasureId();
        if (nmId != null) {
            String toMeasureLevelCode = levelUpQueryPort.findLevelApprovalByMeasureApprovalId(approvalId)
                    .map(MeasureLevelApproval::getToMeasureLevelCode)
                    .orElse(null);
            nodeMeasureQueryPort.findById(nmId).ifPresent(measure ->
                    approvalMyApprovalsSystemLogRecorder.recordRecheckLevelUp(measure, toMeasureLevelCode));
        }

        notifyOwnerReReviewAndSendMail(approvalId, approval, comment);
    }

    /**
     * 2.3 재검토: Owner 알림 + 메일(To=Owner, CC=Controller·ML·PMO).
     * {@code measure_level_approval.to_measure_level_code} 기준으로 ILn 표기.
     */
    private void notifyOwnerReReviewAndSendMail(Long approvalId, MeasureApproval approval, String comment) {
        Long nodeMeasureId = approval.getNodeMeasureId();
        if (nodeMeasureId == null) {
            log.warn("레벨상향 반려 알림/메일 생략: nodeMeasureId 없음 approvalId={}", approvalId);
            return;
        }
        String toMeasureLevelCode = levelUpQueryPort.findLevelApprovalByMeasureApprovalId(approvalId)
                .map(MeasureLevelApproval::getToMeasureLevelCode)
                .filter(c -> c != null && !c.isBlank())
                .orElse(null);
        if (toMeasureLevelCode == null) {
            log.warn("레벨상향 반려 알림/메일 생략: measure_level_approval 또는 to_measure_level_code 없음 approvalId={}", approvalId);
            return;
        }
        MeasureLevelCode levelCode;
        try {
            levelCode = MeasureLevelCode.fromCode(toMeasureLevelCode);
        } catch (IllegalArgumentException e) {
            log.warn("레벨상향 반려 알림/메일 생략: 알 수 없는 toMeasureLevelCode={} approvalId={}", toMeasureLevelCode, approvalId);
            return;
        }

        var measureOpt = nodeMeasureQueryPort.findById(nodeMeasureId);
        if (measureOpt.isEmpty()) {
            log.warn("레벨상향 반려 알림/메일 생략: Measure 없음 nodeMeasureId={}", nodeMeasureId);
            return;
        }
        var measure = measureOpt.get();
        Long ownerId = measure.getMeasureOwnerId();
        if (ownerId != null) {
            recheckRequestAlarmNotifyUseCase.notify(RecheckRequestAlarmNotifyCommand.builder()
                    .nodeBusinessId(measure.getNodeBusinessId())
                    .nodeMeasureId(measure.getId())
                    .measureTrackingId(measure.getTrackingId())
                    .measureName(measure.getName())
                    .measureLevelCode(levelCode)
                    .receiverMeasureOwnerId(String.valueOf(ownerId))
                    .comment(comment != null ? comment : "")
                    .build());
        } else {
            log.warn("레벨상향 반려 알림 생략: Measure Owner 없음 measureId={}", measure.getId());
        }

        approvalRequestMailSender.sendLevelUpReReviewRequest(measure, toMeasureLevelCode, comment);
    }

    private ApproverCommandValidationErrorResponse toValidationErrorResponse(Long approvalId) {
        Long nodeMeasureId = levelUpQueryPort.findApprovalById(approvalId)
                .map(MeasureApproval::getNodeMeasureId)
                .filter(Objects::nonNull)
                .orElse(null);
        String trackingId = nodeMeasureId != null
                ? nodeMeasureQueryPort.findById(nodeMeasureId)
                        .map(m -> m.getTrackingId())
                        .orElse(null)
                : null;
        return new ApproverCommandValidationErrorResponse(approvalId, nodeMeasureId, trackingId, false);
    }
}
