package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.biz.measure.approval.api.dto.NodeMeasureResponse;
import com.lge.winx.biz.alarm.application.dto.ApprovalRequestAlarmNotifyCommand;
import com.lge.winx.biz.alarm.application.port.ApprovalRequestAlarmNotifyUseCase;
import com.lge.winx.biz.measure.approval.application.component.ApprovalHistoryLogRecorder;
import com.lge.winx.biz.measure.approval.application.component.ApprovalRequestMailSender;
import com.lge.winx.biz.measure.approval.application.dto.LevelUpApprovalRequestCommand;
import com.lge.winx.biz.measure.approval.application.dto.MeasureApprovalSaveCommand;
import com.lge.winx.biz.measure.approval.application.enums.LevelApprovalProcess;
import com.lge.winx.biz.measure.approval.application.port.LevelUpApprovalRequestUseCase;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalCommandPort;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalLevelUpQueryPort;
import com.lge.winx.account.access.application.UserBusinessRoleResolver;
import com.lge.winx.biz.measure.measurelog.persistence.port.NodeMeasureUpdateTimePort;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureValidationUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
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
 * 레벨상향 승인 요청 UseCase 구현 (IL1~IL4).
 * Level-up 관련 로직은 모두 여기서 직접 구현. drop/transfer/level-up 공통으로 쓰는 Port·History·UpdateTime은 동일하게 주입받아 사용.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class LevelUpApprovalRequestCommandService implements LevelUpApprovalRequestUseCase {

    private final MeasureApprovalCommandPort measureApprovalCommandPort;
    private final MeasureApprovalLevelUpQueryPort levelUpQueryPort;
    private final NodeMeasureValidationUseCase measureValidationUseCase;
    private final UserBusinessRoleResolver userBusinessRoleResolver;
    private final ApprovalHistoryLogRecorder approvalHistoryLogRecorder;
    private final NodeMeasureUpdateTimePort measureUpdateTimePort;
    private final ProcessRequestSystemLogUseCase processRequestSystemLogUseCase;
    private final ApprovalRequestAlarmNotifyUseCase approvalRequestAlarmNotifyUseCase;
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
    public NodeMeasureResponse execute(LevelUpApprovalRequestCommand command) {
        // 요청 파라미터 분해
        Long measureId = command.getMeasureId();
        String comment = command.getComment();
        MeasureLevelCode fromLevel = toFromLevel(command.getFromMeasureLevelCode());

        // 레벨 상향 대상 레벨·프로세스 결정
        LevelUpTarget target = resolveLevelUpTarget(fromLevel);
        String fromCode = fromLevel.getCode();
        String toCode = target.toCode();
        LevelApprovalProcess process = target.process();

        // Level-up 전용: 이중 요청 방지
        if (levelUpQueryPort.existsRequestApprovalByMeasureId(measureId)) {
            log.error("이중 요청 차단: measure에 진행 중인 승인 요청 존재 measureId={}", measureId);
            throw new CustomApiException(BaseErrorCode.APPROVAL_DUPLICATE_REQUEST);
        }
        // 과제 유효성 검증 및 권한 체크
        NodeMeasure measure = measureValidationUseCase.validateCompleteness(measureId, fromCode);
        validateLevelUpApprovalRequestPermission(measure);

        // 요청자·승인자·승인 요청 엔터티 생성부터 알림·메일까지 일괄 처리
        String userId = ContextInfoUtil.getContextUser().id();
        log.info(
                "APPROVAL_SERVICE action=LEVEL_UP stage=START measureId={} requesterId={} fromMeasureLevelCode={} toMeasureLevelCode={} commentPreview={}",
                measureId, userId, fromCode, toCode, safePreview(comment, 30));
        // measure_approval + level_approval_detail 생성
        Long measureApprovalId = createLevelUpApprovalRequest(userId, measureId, fromCode, toCode, comment);
        // 첫 승인자(다음 결재자) 조회
        Long firstApproverId = resolveFirstApprover(measure, process);
        // 레벨 상향 결재자(measure_approver) 저장
        Long measureApproverId = saveLevelUpApprover(measureApprovalId, firstApproverId);
        // 히스토리 기록 + 과제 update_time 갱신
        recordLevelUpHistoryAndUpdateTime(measure, measureApprovalId, measureApproverId, comment);
        // 레벨상향 승인 요청 시스템 로그 저장
        saveLevelUpSystemLog(measure, fromLevel);
        // 승인자에게 레벨상향 요청 알림
        notifyLevelUpRequestAlarm(measure, toCode, firstApproverId);
        // 승인자에게 레벨상향 승인 요청 메일 발송 (2.1: 해당 단계 승인자 1인만)
        sendLevelUpApprovalMail(measure, userId, process, firstApproverId);

        // 승인 요청 처리 결과 반환
        NodeMeasureResponse result = NodeMeasureResponse.builder().nodeMeasureId(measure.getId()).build();
        log.info(
                "APPROVAL_SERVICE action=LEVEL_UP stage=END measureId={} nodeMeasureId={} requesterId={}",
                measureId, result == null ? null : result.getNodeMeasureId(), userId);
        return result;
    }

    /** measure_approval + level_approval_detail 생성 */
    private Long createLevelUpApprovalRequest(String requester, Long measureId, String fromMeasureLevelCode,
                                              String toMeasureLevelCode, String comment) {
        log.info("승인요청 로그: requesterId={} nodeMeasureId={}, fromMeasureLevelCode={}, toMeasureLevelCode={}",
                requester, measureId, fromMeasureLevelCode, toMeasureLevelCode);
        int requestCount = levelUpQueryPort.countLevelUpApprovalRequestsByNodeMeasureIdAndFromLevel(measureId, fromMeasureLevelCode);
        MeasureApprovalSaveCommand command = MeasureApprovalSaveCommand.builder()
                .nodeMeasureId(measureId)
                .approvalTypeCode(ComApprovalTypeCode.LEVEL_UP.getCode())
                .approvalStatusCode(ComApprovalStatusCode.REQUEST.getCode())
                .measureLevelCode(fromMeasureLevelCode)
                .requesterId(requester)
                .requestDate(AppClock.nowDateTime())
                .comment(comment)
                .requestCount(requestCount)
                .regId(requester)
                .build();
        Long measureApprovalId = measureApprovalCommandPort.create(command);
        measureApprovalCommandPort.createLevelApprovalDetail(measureApprovalId, fromMeasureLevelCode, toMeasureLevelCode);
        return measureApprovalId;
    }

    /** 첫 승인자(다음 결재자) 조회 */
    private Long resolveFirstApprover(NodeMeasure measure, LevelApprovalProcess process) {
        return process.getNextApproverId(measure, 0)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_APPROVER_REQUIRED));
    }

    /** 레벨 상향 결재자(measure_approver) 저장 */
    private Long saveLevelUpApprover(Long measureApprovalId, Long firstApproverId) {
        return measureApprovalCommandPort.saveApproverForRequest(measureApprovalId, firstApproverId, 1);
    }

    /** 히스토리 기록 + 과제 update_time 갱신 */
    private void recordLevelUpHistoryAndUpdateTime(NodeMeasure measure, Long measureApprovalId, Long measureApproverId, String comment) {
        approvalHistoryLogRecorder.recordLevelUpRequestHistoryAndLog(
                measureApprovalId, measureApproverId, measure.getId(), measure.getMeasureLevelCode(), comment);
        measureUpdateTimePort.updateTime(measure.getId());
    }

    /** 레벨상향 승인 요청 시스템 로그 저장 */
    private void saveLevelUpSystemLog(NodeMeasure measure, MeasureLevelCode fromLevel) {
        processRequestSystemLogUseCase.save(
                fromLevel,
                ApprovalRequestTypeCode.LEVEL_UP,
                measure.getNodeBusinessId(),
                measure.getId());
    }

    /** 승인자에게 레벨상향 요청 알림 */
    private void notifyLevelUpRequestAlarm(NodeMeasure measure, String toCode, Long firstApproverId) {
        approvalRequestAlarmNotifyUseCase.notify(ApprovalRequestAlarmNotifyCommand.builder()
                .nodeBusinessId(measure.getNodeBusinessId())
                .nodeMeasureId(measure.getId())
                .measureTrackingId(measure.getTrackingId())
                .measureName(measure.getName())
                .measureLevelCode(MeasureLevelCode.fromCode(toCode))
                .receiverApproverId(String.valueOf(firstApproverId))
                .build());
    }

    /** 결재자에게 레벨상향 승인 요청 메일 발송 (2.1: 해당 단계 승인자만) */
    private void sendLevelUpApprovalMail(NodeMeasure measure, String requesterId, LevelApprovalProcess process,
                                         Long currentApproverUserId) {
        approvalRequestMailSender.sendLevelUpApprovalRequest(measure, requesterId, process, currentApproverUserId);
    }

    /** 외부에서 받은 레벨 코드(00~03)를 enum으로 변환. IL4(04)는 from으로 불가. */
    private static MeasureLevelCode toFromLevel(String fromMeasureLevelCode) {
        if (fromMeasureLevelCode == null || fromMeasureLevelCode.isBlank()) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
        try {
            MeasureLevelCode level = MeasureLevelCode.fromCode(fromMeasureLevelCode);
            if (level == MeasureLevelCode.IL4) {
                throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
            }
            return level;
        } catch (IllegalArgumentException e) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
    }

    /** from 레벨에 따른 to 레벨·프로세스 매핑 */
    private LevelUpTarget resolveLevelUpTarget(MeasureLevelCode fromLevel) {
        return switch (fromLevel) {
            case IL0 -> new LevelUpTarget(MeasureLevelCode.IL1.getCode(), LevelApprovalProcess.IL1);
            case IL1 -> new LevelUpTarget(MeasureLevelCode.IL2.getCode(), LevelApprovalProcess.IL2);
            case IL2 -> new LevelUpTarget(MeasureLevelCode.IL3.getCode(), LevelApprovalProcess.IL3);
            case IL3 -> new LevelUpTarget(MeasureLevelCode.IL4.getCode(), LevelApprovalProcess.IL4);
            default -> throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        };
    }

    private record LevelUpTarget(String toCode, LevelApprovalProcess process) {
    }

    private void validateLevelUpApprovalRequestPermission(NodeMeasure measure) {
        Long currentUserId = ContextInfoUtil.getContextMemberNoToLong();
        if (currentUserId != null && measure.getMeasureOwnerId() != null
                && currentUserId.equals(measure.getMeasureOwnerId())) {
            return;
        }
        if (userBusinessRoleResolver.isPmoOrAdmin(currentUserId, measure.getNodeBusinessId())) {
            return;
        }
        log.warn("승인 요청 권한 없음: userId={}, measureId={}, measureOwnerId={}, nodeBusinessId={}",
                currentUserId, measure.getId(), measure.getMeasureOwnerId(), measure.getNodeBusinessId());
        throw new CustomApiException(BaseErrorCode.APPROVAL_UNAUTHORIZED_REQUESTER);
    }
}
