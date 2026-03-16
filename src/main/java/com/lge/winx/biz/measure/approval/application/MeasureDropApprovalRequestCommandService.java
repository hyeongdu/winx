package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.account.access.application.UserBusinessRoleResolver;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.account.util.UserIdParseUtil;
import com.lge.winx.biz.alarm.application.dto.DropRequestAlarmNotifyCommand;
import com.lge.winx.biz.alarm.application.port.DropRequestAlarmNotifyUseCase;
import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureDropApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.NodeMeasureResponse;
import com.lge.winx.biz.measure.approval.application.dto.MeasureApprovalSaveCommand;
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
import com.lge.winx.mail.application.port.SendTemplateMailUseCase;
import com.lge.winx.mail.dto.ApprovalMailDto;
import com.lge.winx.mail.enums.MailTemplate;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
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
    private final MeasureApprovalHistoryLogCommandService approvalHistoryLogService;
    private final NodeMeasureQueryPort measureQueryPort;
    private final NodeMeasureUpdateTimePort measureUpdateTimePort;
    private final UserBusinessRoleResolver userBusinessRoleResolver;
    private final ProcessRequestSystemLogUseCase processRequestSystemLogUseCase;
    private final DropRequestAlarmNotifyUseCase dropRequestAlarmNotifyUseCase;
    private final SendTemplateMailUseCase sendTemplateMailUseCase;
    private final UserQueryPort userQueryPort;

    private static final DateTimeFormatter REQUEST_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @Override
    public NodeMeasureResponse execute(CreateMeasureDropApprovalRequest request) {
        Long measureId = request.getMeasureId();
        NodeMeasure measure = measureQueryPort.findById(measureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_MEASURE_NOT_FOUND));
        validateMeasureDropRequestPermission(measure);
        String requesterId = ContextInfoUtil.getContextUser().id();
        String dropReason = request.getDropReason();
        return executeDropApprovalRequest(measure, dropReason, requesterId);
    }

    /**
     * DROP 승인 요청 1건 실행.
     * measure_approval·measure_drop_approval·measure_approver 생성, 히스토리·update_time·시스템 로그 저장 후 알림·메일 발송.
     */
    private NodeMeasureResponse executeDropApprovalRequest(NodeMeasure measure, String dropReason, String requesterId) {
        // 결재자(PMO) 필수 검증
        Long pmoId = measure.getPmoId();
        if (pmoId == null) {
            throw new CustomApiException(BaseErrorCode.APPROVAL_APPROVER_REQUIRED);
        }

        // measure_approval 생성 (승인 요청 마스터)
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

        // measure_drop_approval 생성 (DROP 전용 상세)
        measureApprovalCommandPort.createDropDetail(measureApprovalId, dropReason);

        // measure_approver 생성 (결재자 1명, PMO)
        Long measureApproverId = measureApprovalCommandPort.saveApproverForRequest(measureApprovalId, pmoId, 1);

        // 승인 요청 히스토리 및 로그 기록
        approvalHistoryLogService.recordDropRequestHistoryAndLog(
                measureApprovalId, measureApproverId, measure.getId(), measure.getMeasureLevelCode(), dropReason);

        // 과제 update_time 갱신
        measureUpdateTimePort.updateTime(measure.getId());

        // DROP 승인 요청 시스템 로그 저장
        processRequestSystemLogUseCase.save(
                MeasureLevelCode.fromCode(measure.getMeasureLevelCode()),
                ApprovalRequestTypeCode.DROP,
                measure.getNodeBusinessId(),
                measure.getId());

        // PMO에게 Drop 요청 알림 저장 (앱 내 알림)
        dropRequestAlarmNotifyUseCase.notify(DropRequestAlarmNotifyCommand.builder()
                .nodeBusinessId(measure.getNodeBusinessId())
                .nodeMeasureId(measure.getId())
                .measureTrackingId(measure.getTrackingId())
                .measureName(measure.getName())
                .comment(dropReason)
                .receiverPmoId(String.valueOf(pmoId))
                .build());

        // 결재자·요청자 1회 조회 후 메일 발송
        sendApprovalRequestMail(getApprovalMailRecipients(pmoId, requesterId), measure.getName(), dropReason);

        return NodeMeasureResponse.builder().nodeMeasureId(measure.getId()).build();
    }

    /**
     * Drop 승인 요청 메일 발송.
     * 결재자 미존재 또는 이메일 없으면 발송 생략. 발송 실패 시 예외는 MailService에서 로그만.
     */
    private void sendApprovalRequestMail(ApprovalMailRecipients recipients, String measureTitle, String dropReason) {
        sendApprovalRequestMail(recipients.approver(), recipients.requester(), measureTitle, dropReason);
    }

    private void sendApprovalRequestMail(User approver, User requester, String measureTitle, String dropReason) {
        if (approver == null || approver.getEmail() == null || approver.getEmail().isBlank()) {
            log.warn("[Mail] Drop 승인 요청 메일 발송 생략: 결재자 미존재 또는 이메일 없음.");
            return;
        }
        String approverName = (approver.getName() != null && !approver.getName().isBlank()) ? approver.getName() : "-";
        String requesterName = (requester != null && requester.getName() != null && !requester.getName().isBlank())
                ? requester.getName() : "-";
        String requestDate = AppClock.nowDateTime().format(REQUEST_DATE_FORMAT);

        ApprovalMailDto mailData = ApprovalMailDto.builder()
                .approverName(approverName)
                .requesterName(requesterName)
                .requestType(ComApprovalTypeCode.DROP)
                .measureTitle(measureTitle)
                .requestDate(requestDate)
                .build();
        sendTemplateMailUseCase.send(approver.getEmail(), MailTemplate.APPROVAL, mailData);
    }

    /** 결재자(PMO)·요청자(컨텍스트 사용자) User 1회 배치 조회. */
    private ApprovalMailRecipients getApprovalMailRecipients(Long pmoId, String requesterId) {
        Set<Long> userIds = new HashSet<>();
        userIds.add(pmoId);
        Long requesterIdLong = UserIdParseUtil.parseLongOrNull(requesterId);
        if (requesterIdLong != null) {
            userIds.add(requesterIdLong);
        }
        Map<Long, User> userMap = userQueryPort.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));
        return new ApprovalMailRecipients(userMap.get(pmoId), requesterIdLong != null ? userMap.get(requesterIdLong) : null);
    }

    private record ApprovalMailRecipients(User approver, User requester) {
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
