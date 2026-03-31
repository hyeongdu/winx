package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.biz.alarm.application.dto.ApprovalCanceledAlarmNotifyCommand;
import com.lge.winx.biz.alarm.application.port.ApprovalCanceledAlarmNotifyUseCase;
import com.lge.winx.biz.measure.approval.api.dto.ApproverCommandRequest;
import com.lge.winx.biz.measure.approval.api.dto.ApproverCommandValidationErrorResponse;
import com.lge.winx.biz.measure.approval.application.enums.LevelApprovalProcess;
import com.lge.winx.biz.measure.approval.application.component.ApprovalHistoryLogRecorder;
import com.lge.winx.biz.measure.approval.application.component.ApprovalMyApprovalsSystemLogRecorder;
import com.lge.winx.biz.measure.approval.application.component.ApprovalRequestMailSender;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalLevelUpApproveCancelUseCase;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalCommandPort;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalLevelUpQueryPort;
import com.lge.winx.biz.measure.measurelog.persistence.port.NodeMeasureUpdateTimePort;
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

/**
 * 레벨상향 승인 취소 UseCase 구현.
 * 순차 승인(IL2/IL3)에서만 가능. approval=REQUEST, 본인이 승인(APPROVED)한 approver가 있고, 다음 승인자가 REQUEST일 때만 취소 가능.
 * 단, IL3(IL2 -> IL3)는 Controller 1차 승인(order=1)만 승인취소 가능.
 * 처리: 승인 취소 이력/로그 기록 → 본인 approver를 승인취소(03)로 기록 → 다음 승인자 approver는 삭제하지 않고 05(SKIPPED_BY_APPROVAL_CANCEL)로 변경.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class MeasureApprovalLevelUpApproveCancelCommandService implements MeasureApprovalLevelUpApproveCancelUseCase {

    private static final String IL2_LEVEL_CODE = LevelApprovalProcess.IL2.getLevelCode();
    private static final String IL3_LEVEL_CODE = LevelApprovalProcess.IL3.getLevelCode();

    private final MeasureApprovalLevelUpQueryPort levelUpQueryPort;
    private final MeasureApprovalCommandPort measureApprovalCommandPort;
    private final ApprovalHistoryLogRecorder approvalHistoryLogRecorder;
    private final ApprovalMyApprovalsSystemLogRecorder approvalMyApprovalsSystemLogRecorder;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final NodeMeasureUpdateTimePort nodeMeasureUpdateTimePort;
    /** 승인 취소 알림(기존 UseCase·메시지 그대로) */
    private final ApprovalCanceledAlarmNotifyUseCase approvalCanceledAlarmNotifyUseCase;
    /** 승인 취소 메일 */
    private final ApprovalRequestMailSender approvalRequestMailSender;

    @Override
    public List<ApproverCommandValidationErrorResponse> execute(ApproverCommandRequest request) {
        Long actualApproverIdLong = ContextInfoUtil.getContextMemberNoToLong();
        String comment = request.getComment();
        List<ApproverCommandValidationErrorResponse> validationErrors = new ArrayList<>();
        List<Long> passedApprovalIds = new ArrayList<>();

        for (Long approvalId : request.getApprovalIdList()) {
            try {
                validateForApproveCancel(approvalId, actualApproverIdLong);
                passedApprovalIds.add(approvalId);
            } catch (Exception e) {
                validationErrors.add(toValidationErrorResponse(approvalId));
                log.warn("레벨상향 승인 취소 검증 실패 approvalId={} cause={}", approvalId, e.getMessage());
            }
        }

        if (validationErrors.isEmpty()) {
            for (Long approvalId : passedApprovalIds) {
                processApproveCancel(approvalId, actualApproverIdLong, comment);
            }
        }

        return validationErrors;
    }

    /**
     * 승인 취소 가능 여부 검증.
     * <ul>
     *   <li>approval: 존재, 타입=LEVEL_UP, 상태=REQUEST</li>
     *   <li>순차 승인(IL2/IL3)만 허용 (IL3는 1차 Controller 승인만 취소 가능)</li>
     *   <li>본인이 승인(APPROVED)한 approver 존재, 그 다음 순서에 REQUEST 상태 approver 존재(마지막 승인자는 취소 불가)</li>
     * </ul>
     */
    private void validateForApproveCancel(Long approvalId, Long actualApproverIdLong) {
        MeasureApproval approval = levelUpQueryPort.findApprovalById(approvalId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_NOT_FOUND));
        if (!ComApprovalTypeCode.LEVEL_UP.getCode().equals(approval.getApprovalTypeCode())) {
            log.error("승인 취소 불가: 레벨상향 건이 아님 approvalId={}", approvalId);
            throw new CustomApiException(BaseErrorCode.APPROVAL_NOT_IN_REQUEST_STATUS);
        }
        if (!ComApprovalStatusCode.REQUEST.getCode().equals(approval.getApprovalStatusCode())) {
            log.error("승인 취소 불가: approval이 요청 상태가 아님 approvalId={} status={}", approvalId, approval.getApprovalStatusCode());
            throw new CustomApiException(BaseErrorCode.APPROVAL_ALREADY_DECIDED);
        }

        MeasureLevelApproval levelApproval = levelUpQueryPort.findLevelApprovalByMeasureApprovalId(approvalId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_NOT_FOUND));
        String toLevelCode = levelApproval.getToMeasureLevelCode();
        if (!IL2_LEVEL_CODE.equals(toLevelCode) && !IL3_LEVEL_CODE.equals(toLevelCode)) {
            log.error("승인 취소 불가: 순차 승인(IL1 -> IL2, IL2 -> IL3)에서만 가능 approvalId={} toLevelCode={}", approvalId, toLevelCode);
            throw new CustomApiException(BaseErrorCode.APPROVAL_NOT_IN_REQUEST_STATUS);
        }

        List<MeasureApprover> approvers = levelUpQueryPort.findApproversByMeasureApprovalIdOrderByApprovalOrderAsc(approvalId);
        MeasureApprover myApprovedApprover = approvers.stream()
                .filter(a -> Objects.equals(a.getActualApproverId(), actualApproverIdLong)
                        && ComApprovalApproverStatusCode.APPROVED.getCode().equals(a.getApprovalApproverStatusCode()))
                .findFirst()
                .orElseThrow(() -> {
                    log.error("승인 취소 불가: 본인이 승인한 approver 없음 approvalId={} actualApproverId={}", approvalId, actualApproverIdLong);
                    return new CustomApiException(BaseErrorCode.APPROVAL_UNAUTHORIZED_APPROVER);
                });

        Integer myOrder = myApprovedApprover.getApprovalOrder();
        if (IL3_LEVEL_CODE.equals(toLevelCode) && !Integer.valueOf(1).equals(myOrder)) {
            log.error("승인 취소 불가: IL2 -> IL3는 1차 승인자(Controller)만 승인취소 가능 approvalId={} myOrder={}", approvalId, myOrder);
            throw new CustomApiException(BaseErrorCode.APPROVAL_UNAUTHORIZED_APPROVER);
        }
        boolean hasNextRequestApprover = approvers.stream()
                .anyMatch(a -> a.getApprovalOrder() != null && a.getApprovalOrder() > myOrder
                        && ComApprovalApproverStatusCode.REQUEST.getCode().equals(a.getApprovalApproverStatusCode()));
        if (!hasNextRequestApprover) {
            log.error("승인 취소 불가: 다음 승인자가 요청 상태가 아님(마지막 승인자는 취소 불가) approvalId={}", approvalId);
            throw new CustomApiException(BaseErrorCode.APPROVAL_NOT_IN_REQUEST_STATUS);
        }
    }

    /**
     * 승인 취소 처리: 이력/로그 기록 → 본인 approver 승인취소(03) 기록 → 다음 승인자 approver는 05(SKIPPED_BY_APPROVAL_CANCEL)로 변경.
     */
    private void processApproveCancel(Long approvalId, Long actualApproverIdLong, String comment) {
        // 승인 건·승인자 목록 조회 (검증 단계에서 통과한 건이므로 존재 보장)
        MeasureApproval approval = levelUpQueryPort.findApprovalById(approvalId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_NOT_FOUND));
        List<MeasureApprover> approvers = levelUpQueryPort.findApproversByMeasureApprovalIdOrderByApprovalOrderAsc(approvalId);

        // 본인이 실제 승인(APPROVED) 처리한 approver 행 조회 (취소 대상)
        MeasureApprover myApprovedApprover = approvers.stream()
                .filter(a -> Objects.equals(a.getActualApproverId(), actualApproverIdLong)
                        && ComApprovalApproverStatusCode.APPROVED.getCode().equals(a.getApprovalApproverStatusCode()))
                .findFirst()
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_UNAUTHORIZED_APPROVER));

        // 본인 순서보다 뒤에 있고, 아직 요청(REQUEST) 상태인 다음 승인자 행 ID 목록 (05로 변경 대상)
        Integer myOrder = myApprovedApprover.getApprovalOrder();
        List<Long> nextApproverIdsToUpdate = approvers.stream()
                .filter(a -> a.getApprovalOrder() != null && a.getApprovalOrder() > myOrder
                        && ComApprovalApproverStatusCode.REQUEST.getCode().equals(a.getApprovalApproverStatusCode()))
                .map(MeasureApprover::getId)
                .toList();

        // 이력/로그 기록용 measure 레벨 코드 (approval 기준, 없으면 ERROR)
        Long nodeMeasureId = approval.getNodeMeasureId();
        String measureLevelCode = approval.getMeasureLevelCode();
        if (measureLevelCode == null || measureLevelCode.isBlank()) {
            log.error("승인 취소 불가: measure_level_code 없음 approvalId={}", approvalId);
            throw new CustomApiException(BaseErrorCode.APPROVAL_NOT_IN_REQUEST_STATUS);
        }

        // 본인 approver를 승인취소(APPROVAL_CANCELLED) 상태로 기록 (approved_date·actual_approver_id는 이력 보존)
        measureApprovalCommandPort.updateApproverAsCancelled(myApprovedApprover.getId());
        // 다음 승인자 approver는 삭제하지 않고 05(SKIPPED_BY_APPROVAL_CANCEL)로 변경 (이력 유지, 다음 승인자에게 노출 안 됨)
        measureApprovalCommandPort.updateApproversToSkippedByApprovalCancel(nextApproverIdsToUpdate);
        // 승인 헤더도 승인취소 상태로 갱신 (승인목록/집계에서 REQUEST로 남지 않도록 정합성 보장)
        measureApprovalCommandPort.updateApprovalAsApprovalCancelled(approvalId);

        // 승인 취소 이력(measure_approval_history) 및 measure 로그(measure_log) 기록
        approvalHistoryLogRecorder.recordHistoryAndLog(
                approvalId,
                myApprovedApprover.getId(),
                nodeMeasureId,
                ComApprovalTypeCode.LEVEL_UP.getCode(),
                ComApprovalLogTypeCode.APPROVAL_CANCELLED.getCode(),
                measureLevelCode,
                ComMeasureLogTargetCode.APPROVAL.getCode(),
                MeasureLogTypeCode.LEVEL_UP_APPROVED_CANCELLED.getCode(),
                comment);

        MeasureLevelApproval levelApprovalForSysLog =
                levelUpQueryPort.findLevelApprovalByMeasureApprovalId(approvalId).orElse(null);
        if (nodeMeasureId != null) {
            nodeMeasureQueryPort.findById(nodeMeasureId).ifPresent(measure ->
                    approvalMyApprovalsSystemLogRecorder.recordLevelUpApprovalCancel(measure, levelApprovalForSysLog));
        }

        // node_measure 갱신 시각 갱신
        if (nodeMeasureId != null) {
            nodeMeasureUpdateTimePort.updateTime(nodeMeasureId);
        }

        notifyOwnerApprovalCanceled(approvalId, comment);
    }

    /** 승인 취소 시 Owner 알림 + 승인 취소 메일. */
    private void notifyOwnerApprovalCanceled(Long approvalId, String comment) {
        MeasureLevelApproval levelApproval = levelUpQueryPort.findLevelApprovalByMeasureApprovalId(approvalId)
                .orElse(null);
        if (levelApproval == null || levelApproval.getToMeasureLevelCode() == null
                || levelApproval.getToMeasureLevelCode().isBlank()) {
            log.warn("승인 취소 알림 생략: measure_level_approval 없음 approvalId={}", approvalId);
            return;
        }
        MeasureLevelCode levelCode;
        try {
            levelCode = MeasureLevelCode.fromCode(levelApproval.getToMeasureLevelCode());
        } catch (IllegalArgumentException e) {
            log.warn("승인 취소 알림 생략: toMeasureLevelCode={} approvalId={}",
                    levelApproval.getToMeasureLevelCode(), approvalId);
            return;
        }
        MeasureApproval approval = levelUpQueryPort.findApprovalById(approvalId).orElse(null);
        if (approval == null || approval.getNodeMeasureId() == null) {
            return;
        }
        var measureOpt = nodeMeasureQueryPort.findById(approval.getNodeMeasureId());
        if (measureOpt.isEmpty()) {
            log.warn("승인 취소 알림 생략: Measure 없음 nodeMeasureId={}", approval.getNodeMeasureId());
            return;
        }
        var measure = measureOpt.get();
        Long ownerId = measure.getMeasureOwnerId();
        if (ownerId != null) {
            approvalCanceledAlarmNotifyUseCase.notify(ApprovalCanceledAlarmNotifyCommand.builder()
                    .nodeBusinessId(measure.getNodeBusinessId())
                    .nodeMeasureId(measure.getId())
                    .measureTrackingId(measure.getTrackingId())
                    .measureName(measure.getName())
                    .measureLevelCode(levelCode)
                    .receiverMeasureOwnerId(String.valueOf(ownerId))
                    .build());
        } else {
            log.warn("승인 취소 알림 생략: Measure Owner 없음 measureId={}", measure.getId());
        }

        approvalRequestMailSender.sendLevelUpApprovalCanceledNotify(
                measure, levelApproval.getToMeasureLevelCode(), comment);
    }

    /**
     * 검증 실패 건의 응답 DTO 생성. approvalId로 nodeMeasureId·trackingId를 조회해 담는다.
     */
    private ApproverCommandValidationErrorResponse toValidationErrorResponse(Long approvalId) {
        Long nodeMeasureId = levelUpQueryPort.findApprovalById(approvalId)
                .map(MeasureApproval::getNodeMeasureId)
                .filter(Objects::nonNull)
                .orElse(null);
        String trackingId = nodeMeasureId != null
                ? nodeMeasureQueryPort.findById(nodeMeasureId).map(m -> m.getTrackingId()).orElse(null)
                : null;
        return new ApproverCommandValidationErrorResponse(approvalId, nodeMeasureId, trackingId, false);
    }
}
