package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.account.access.application.UserBusinessRoleResolver;
import com.lge.winx.biz.alarm.application.dto.DropRequestAlarmNotifyCommand;
import com.lge.winx.biz.alarm.application.port.DropRequestAlarmNotifyUseCase;
import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureDropApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.NodeMeasureResponse;
import com.lge.winx.biz.measure.approval.application.component.ApprovalRequestMailSender;
import com.lge.winx.biz.measure.approval.application.dto.MeasureApprovalSaveCommand;
import com.lge.winx.biz.measure.approval.application.component.ApprovalHistoryLogRecorder;
import com.lge.winx.biz.measure.approval.application.port.MeasureDropApprovalRequestUseCase;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalCommandPort;
import com.lge.winx.biz.measure.measureLog.persistence.port.NodeMeasureUpdateTimePort;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.syslog.application.enums.shared.ApprovalRequestTypeCode;
import com.lge.winx.biz.syslog.application.port.ProcessRequestSystemLogUseCase;
import com.lge.winx.common.enums.ComApprovalStatusCode;
import com.lge.winx.common.enums.ComApprovalTypeCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Drop 승인 요청 UseCase 구현.
 * Drop 관련 조회·권한 검증 및 measure_approval/measure_drop_approval/measure_approver/히스토리 생성까지 수행.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class MeasureDropApprovalRequestCommandService implements MeasureDropApprovalRequestUseCase {

    private final MeasureApprovalCommandPort measureApprovalCommandPort;
    private final ApprovalHistoryLogRecorder approvalHistoryLogRecorder;
    private final NodeMeasureQueryPort measureQueryPort;
    private final NodeMeasureUpdateTimePort measureUpdateTimePort;
    private final UserBusinessRoleResolver userBusinessRoleResolver;
    private final ProcessRequestSystemLogUseCase processRequestSystemLogUseCase;
    private final DropRequestAlarmNotifyUseCase dropRequestAlarmNotifyUseCase;
    private final ApprovalRequestMailSender approvalRequestMailSender;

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
    public NodeMeasureResponse execute(CreateMeasureDropApprovalRequest request) {
        Long measureId = request.getMeasureId();
        NodeMeasure measure = measureQueryPort.findById(measureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_MEASURE_NOT_FOUND));
        String requesterId = ContextInfoUtil.getContextUser().id();
        log.info(
                "APPROVAL_SERVICE action=MEASURE_DROP stage=START measureId={} requesterId={} dropReasonPreview={}",
                measureId, requesterId, safePreview(request.getDropReason(), 30));
        validateMeasureDropRequestPermission(measure);
        String dropReason = request.getDropReason();
        NodeMeasureResponse result = executeDropApprovalRequest(measure, dropReason, requesterId);
        log.info(
                "APPROVAL_SERVICE action=MEASURE_DROP stage=END measureId={} nodeMeasureId={} requesterId={}",
                measureId, result == null ? null : result.getNodeMeasureId(), requesterId);
        return result;
    }

    private NodeMeasureResponse executeDropApprovalRequest(NodeMeasure measure, String dropReason, String requesterId) {
        // 결재자(PMO) 필수 검증
        Long pmoId = measure.getPmoId();
        if (pmoId == null) {
            throw new CustomApiException(BaseErrorCode.APPROVAL_APPROVER_REQUIRED);
        }

        // measure_approval + drop_detail 생성
        Long measureApprovalId = createDropApproval(measure, dropReason, requesterId);
        // measure_approver 생성 (결재자 1명, PMO)
        Long measureApproverId = saveDropApprover(measureApprovalId, pmoId);
        // 히스토리 기록 + 과제 update_time 갱신
        recordDropHistoryAndUpdateTime(measure, measureApprovalId, measureApproverId, dropReason);
        // DROP 승인 요청 시스템 로그 저장
        saveDropSystemLog(measure);
        // PMO에게 Drop 요청 알림 (앱 내 알림)
        notifyDropRequestAlarm(measure, dropReason, pmoId);
        approvalRequestMailSender.sendDropRequestNotify(measure, dropReason);

        // 승인 요청 처리 결과 반환
        return NodeMeasureResponse.builder().nodeMeasureId(measure.getId()).build();
    }

    /** measure_approval + drop_detail 생성 */
    private Long createDropApproval(NodeMeasure measure, String dropReason, String requesterId) {
        MeasureApprovalSaveCommand command = MeasureApprovalSaveCommand.builder()
                .nodeMeasureId(measure.getId())
                .approvalTypeCode(ComApprovalTypeCode.DROP.getCode())
                .approvalStatusCode(ComApprovalStatusCode.REQUEST.getCode())
                .measureLevelCode(measure.getMeasureLevelCode())
                .requesterId(requesterId)
                .requestDate(AppClock.nowDateTime())
                .comment(dropReason)
                .requestCount(0)
                .regId(requesterId)
                .build();
        Long measureApprovalId = measureApprovalCommandPort.create(command);
        measureApprovalCommandPort.createDropDetail(measureApprovalId, dropReason);
        return measureApprovalId;
    }

    /** 결재자(measure_approver) 저장 */
    private Long saveDropApprover(Long measureApprovalId, Long pmoId) {
        return measureApprovalCommandPort.saveApproverForRequest(measureApprovalId, pmoId, 1);
    }

    /** 히스토리 기록 + 과제 update_time 갱신 */
    private void recordDropHistoryAndUpdateTime(NodeMeasure measure, Long measureApprovalId, Long measureApproverId, String dropReason) {
        approvalHistoryLogRecorder.recordDropRequestHistoryAndLog(
                measureApprovalId, measureApproverId, measure.getId(), measure.getMeasureLevelCode(), dropReason);
        measureUpdateTimePort.updateTime(measure.getId());
    }

    /** DROP 승인 요청 시스템 로그 저장 */
    private void saveDropSystemLog(NodeMeasure measure) {
        processRequestSystemLogUseCase.save(
                MeasureLevelCode.fromCode(measure.getMeasureLevelCode()),
                ApprovalRequestTypeCode.DROP,
                measure.getNodeBusinessId(),
                measure.getId());
    }

    /** PMO에게 Drop 요청 알림 저장 (앱 내 알림) */
    private void notifyDropRequestAlarm(NodeMeasure measure, String dropReason, Long pmoId) {
        dropRequestAlarmNotifyUseCase.notify(DropRequestAlarmNotifyCommand.builder()
                .nodeBusinessId(measure.getNodeBusinessId())
                .nodeMeasureId(measure.getId())
                .measureTrackingId(measure.getTrackingId())
                .measureName(measure.getName())
                .comment(dropReason)
                .receiverPmoId(String.valueOf(pmoId))
                .build());
    }

    /** Drop 전용: IL0/IL4 불가, Measure Owner 또는 해당 사업 PMO·Admin만 요청 가능. */
    private void validateMeasureDropRequestPermission(NodeMeasure measure) {
        String levelCode = measure.getMeasureLevelCode();
        if (MeasureLevelCode.IL0.getCode().equals(levelCode) || MeasureLevelCode.IL4.getCode().equals(levelCode)) {
            log.warn("드롭 승인 요청 불가: measure 레벨이 IL0 또는 IL4임 measureId={}, measureLevelCode={}", measure.getId(), levelCode);
            throw new CustomApiException(BaseErrorCode.APPROVAL_DROP_NOT_ALLOWED_FOR_LEVEL);
        }
        Long currentUserId = ContextInfoUtil.getContextMemberNoToLong();
        if (currentUserId != null && measure.getMeasureOwnerId() != null
                && currentUserId.equals(measure.getMeasureOwnerId())) {
            return;
        }
        if (userBusinessRoleResolver.isPmoOrAdmin(currentUserId, measure.getNodeBusinessId())) {
            return;
        }
        log.warn("드롭 승인 요청 권한 없음: userId={}, measureId={}, measureOwnerId={}, nodeBusinessId={}",
                currentUserId, measure.getId(), measure.getMeasureOwnerId(), measure.getNodeBusinessId());
        throw new CustomApiException(BaseErrorCode.APPROVAL_UNAUTHORIZED_REQUESTER);
    }
}
