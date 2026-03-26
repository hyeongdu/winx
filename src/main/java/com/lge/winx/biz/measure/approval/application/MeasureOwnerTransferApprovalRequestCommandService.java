package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.account.access.application.UserBusinessRoleResolver;
import com.lge.winx.biz.alarm.application.dto.AuthorityTransferRequestAlarmNotifyCommand;
import com.lge.winx.biz.alarm.application.port.AuthorityTransferRequestAlarmNotifyUseCase;
import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureOwnerTransferApprovalRequest;
import com.lge.winx.biz.measure.approval.application.component.ApprovalRequestMailSender;
import com.lge.winx.biz.measure.approval.application.dto.MeasureApprovalSaveCommand;
import com.lge.winx.biz.measure.approval.application.component.ApprovalHistoryLogRecorder;
import com.lge.winx.biz.measure.approval.application.port.MeasureOwnerTransferApprovalRequestUseCase;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalCommandPort;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalLevelUpQueryPort;
import com.lge.winx.biz.measure.measurelog.persistence.port.NodeMeasureUpdateTimePort;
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
 * 권한 이관 승인 요청 UseCase 구현.
 * Transfer 관련 조회·권한 검증 및 measure_approval/measure_owner_transfer_approval/measure_approver/히스토리 생성까지 수행.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class MeasureOwnerTransferApprovalRequestCommandService implements MeasureOwnerTransferApprovalRequestUseCase {

    private final MeasureApprovalCommandPort measureApprovalCommandPort;
    private final MeasureApprovalLevelUpQueryPort measureApprovalLevelUpQueryPort;
    private final ApprovalHistoryLogRecorder approvalHistoryLogRecorder;
    private final NodeMeasureQueryPort measureQueryPort;
    private final NodeMeasureUpdateTimePort measureUpdateTimePort;
    private final UserBusinessRoleResolver userBusinessRoleResolver;
    private final ProcessRequestSystemLogUseCase processRequestSystemLogUseCase;
    private final AuthorityTransferRequestAlarmNotifyUseCase authorityTransferRequestAlarmNotifyUseCase;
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
    public void execute(CreateMeasureOwnerTransferApprovalRequest request) {
        String requesterId = ContextInfoUtil.getContextUser().id();
        Long toOwnerId = request.getToMeasureOwnerId();
        String comment = request.getComment();
        int measureCount = request.getMeasureIdList() == null ? 0 : request.getMeasureIdList().size();
        log.info(
                "APPROVAL_SERVICE action=MEASURE_OWNER_TRANSFER stage=START requesterId={} toMeasureOwnerId={} measureIdListSize={} commentPreview={}",
                requesterId, toOwnerId, measureCount, safePreview(comment, 30));
        for (Long measureId : request.getMeasureIdList()) {
            NodeMeasure measure = measureQueryPort.findById(measureId)
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_MEASURE_NOT_FOUND));
            log.info(
                    "APPROVAL_SERVICE action=MEASURE_OWNER_TRANSFER stage=PROCESS measureId={} requesterId={} currentMeasureOwnerId={} nodeBusinessId={}",
                    measureId, requesterId, measure.getMeasureOwnerId(), measure.getNodeBusinessId());
            validateMeasureOwnerTransferRequestPermission(measure);
            if (measureApprovalLevelUpQueryPort.existsRequestApprovalByMeasureIdAndApprovalTypeCode(measureId, ComApprovalTypeCode.AUTHORITY_TRANSFER.getCode())) {
                log.warn("이중 요청 차단: 해당 measure에 진행 중인 권한이관 승인 요청 존재 measureId={}", measureId);
                throw new CustomApiException(BaseErrorCode.APPROVAL_DUPLICATE_REQUEST);
            }
            executeOwnerTransferApprovalRequest(measure, toOwnerId, comment, requesterId);
        }
        log.info(
                "APPROVAL_SERVICE action=MEASURE_OWNER_TRANSFER stage=END requesterId={} toMeasureOwnerId={} processedCount={}",
                requesterId, toOwnerId, measureCount);
    }

    /**
     * 권한 이관 승인 요청 1건 실행.
     * measure_approval·measure_owner_transfer_approval·measure_approver 생성, 히스토리·update_time·시스템 로그·알림·메일까지 한 번에 처리.
     */
    private void executeOwnerTransferApprovalRequest(NodeMeasure measure, Long toOwnerId, String comment, String requesterId) {
        // 결재자(PMO) 필수 검증
        Long pmoId = measure.getPmoId();
        if (pmoId == null) {
            throw new CustomApiException(BaseErrorCode.APPROVAL_APPROVER_REQUIRED);
        }
    
        // measure_approval + owner_transfer_detail 생성
        Long measureApprovalId = createOwnerTransferApproval(measure, toOwnerId, comment, requesterId);
        // measure_approver 생성 (결재자 1명, PMO)
        Long measureApproverId = saveOwnerTransferApprover(measure, measureApprovalId, pmoId);
        // 히스토리 기록 + 과제 update_time 갱신
        recordOwnerTransferHistoryAndUpdateTime(measure, measureApprovalId, measureApproverId, comment);
        // 권한 이관 승인 요청 시스템 로그 저장
        saveOwnerTransferSystemLog(measure);
        // PMO에게 권한 이관 요청 알림
        notifyOwnerTransferRequestAlarm(measure, toOwnerId, comment, pmoId);
        approvalRequestMailSender.sendAuthorityTransferRequestNotify(measure, toOwnerId, comment);
    }

    /** measure_approval + owner_transfer_detail 생성 */
    private Long createOwnerTransferApproval(NodeMeasure measure, Long toOwnerId, String comment, String requesterId) {
        MeasureApprovalSaveCommand command = MeasureApprovalSaveCommand.builder()
                .nodeMeasureId(measure.getId())
                .approvalTypeCode(ComApprovalTypeCode.AUTHORITY_TRANSFER.getCode())
                .approvalStatusCode(ComApprovalStatusCode.REQUEST.getCode())
                .measureLevelCode(measure.getMeasureLevelCode())
                .requesterId(requesterId)
                .requestDate(AppClock.nowDateTime())
                .comment(comment)
                .requestCount(0)
                .regId(requesterId)
                .build();
        Long measureApprovalId = measureApprovalCommandPort.create(command);
        measureApprovalCommandPort.createOwnerTransferDetail(
                measureApprovalId, measure.getMeasureOwnerId(), toOwnerId, comment);
        return measureApprovalId;
    }

    /** 결재자(measure_approver) 저장 */
    private Long saveOwnerTransferApprover(NodeMeasure measure, Long measureApprovalId, Long pmoId) {
        return measureApprovalCommandPort.saveApproverForRequest(measureApprovalId, pmoId, 1);
    }

    /** 히스토리 기록 + 과제 update_time 갱신 */
    private void recordOwnerTransferHistoryAndUpdateTime(NodeMeasure measure, Long measureApprovalId, Long measureApproverId, String comment) {
        approvalHistoryLogRecorder.recordOwnerTransferRequestHistoryAndLog(
                measureApprovalId, measureApproverId, measure.getId(), measure.getMeasureLevelCode(), comment);
        measureUpdateTimePort.updateTime(measure.getId());
    }

    /** 권한 이관 승인 요청 시스템 로그 저장 */
    private void saveOwnerTransferSystemLog(NodeMeasure measure) {
        processRequestSystemLogUseCase.save(
                MeasureLevelCode.fromCode(measure.getMeasureLevelCode()),
                ApprovalRequestTypeCode.AUTHORITY_CHANGE,
                measure.getNodeBusinessId(),
                measure.getId());
    }

    /** PMO에게 권한 이관 요청 알림 */
    private void notifyOwnerTransferRequestAlarm(NodeMeasure measure, Long toOwnerId, String comment, Long pmoId) {
        authorityTransferRequestAlarmNotifyUseCase.notify(AuthorityTransferRequestAlarmNotifyCommand.builder()
                .nodeBusinessId(measure.getNodeBusinessId())
                .nodeMeasureId(measure.getId())
                .measureTrackingId(measure.getTrackingId())
                .measureName(measure.getName())
                .toOwnerId(toOwnerId)
                .comment(comment)
                .receiverPmoId(String.valueOf(pmoId))
                .build());
    }

    /** Transfer 전용: IL0/IL4 불가, Measure Owner 또는 해당 사업 PMO·Admin만 요청 가능. */
    private void validateMeasureOwnerTransferRequestPermission(NodeMeasure measure) {
        String levelCode = measure.getMeasureLevelCode();
        if (MeasureLevelCode.IL0.getCode().equals(levelCode) || MeasureLevelCode.IL4.getCode().equals(levelCode)) {
            log.warn("권한 이관 승인 요청 불가: measure 레벨이 IL0 또는 IL4임 measureId={}, measureLevelCode={}", measure.getId(), levelCode);
            throw new CustomApiException(BaseErrorCode.APPROVAL_OWNER_TRANSFER_NOT_ALLOWED_FOR_LEVEL);
        }
        Long currentUserId = ContextInfoUtil.getContextMemberNoToLong();
        if (currentUserId != null && measure.getMeasureOwnerId() != null
                && currentUserId.equals(measure.getMeasureOwnerId())) {
            return;
        }
        if (userBusinessRoleResolver.isPmoOrAdmin(currentUserId, measure.getNodeBusinessId())) {
            return;
        }
        log.warn("권한 이관 승인 요청 권한 없음: userId={}, measureId={}, measureOwnerId={}, nodeBusinessId={}",
                currentUserId, measure.getId(), measure.getMeasureOwnerId(), measure.getNodeBusinessId());
        throw new CustomApiException(BaseErrorCode.APPROVAL_UNAUTHORIZED_REQUESTER);
    }
}
