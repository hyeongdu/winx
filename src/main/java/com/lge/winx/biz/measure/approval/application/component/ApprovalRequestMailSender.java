package com.lge.winx.biz.measure.approval.application.component;

import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.account.util.UserIdParseUtil;
import com.lge.winx.biz.measure.approval.application.dto.PendingApprovalItem;
import com.lge.winx.biz.measure.approval.application.enums.LevelApprovalProcess;
import com.lge.winx.biz.measure.approval.application.enums.MeasureApproverRole;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.common.enums.ComApprovalTypeCode;
import com.lge.winx.mail.application.port.SendTemplateMailUseCase;
import com.lge.winx.mail.dto.ApprovalMailDto;
import com.lge.winx.mail.dto.ApprovalReminderMailDto;
import com.lge.winx.mail.dto.LevelUpApprovalCompleteMailDto;
import com.lge.winx.mail.dto.LevelUpApprovalMailDto;
import com.lge.winx.mail.enums.MailTemplate;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.AppClock;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 승인 요청 메일 발송 공통 컴포넌트.
 * Drop/레벨상향/권한이관 등 결재자에게 동일 APPROVAL 템플릿으로 발송.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ApprovalRequestMailSender {

    private static final DateTimeFormatter REQUEST_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // --- 레벨 상향 승인 요청 메일 (2.1 규격) - 수정 시 여기만 변경 ---
    private static final String LEVEL_UP_MAIL_SUBJECT_PREFIX = "[LG WinX] [";
    private static final String LEVEL_UP_MAIL_SUBJECT_SUFFIX = " 승인 요청";
    /** 2.2 승인 완료 제목: [LG WinX] [TRACKING_ID] ILn 승인 완료 */
    private static final String LEVEL_UP_COMPLETE_SUBJECT_PREFIX = "[LG WinX] [";
    private static final String LEVEL_UP_MAIL_FALLBACK_RECIPIENT_NAME = "결재 담당자";
    private static final String LEVEL_UP_MAIL_FALLBACK_REQUESTER_NAME = "요청자";

    @Value("${app.base-url:}")
    private String appBaseUrl;

    private final UserQueryPort userQueryPort;
    private final SendTemplateMailUseCase sendTemplateMailUseCase;

    /**
     * 결재자·요청자 User 1회 조회 후 승인 요청 메일 발송.
     * 결재자 미존재 또는 이메일 없으면 로그만 남기고 생략.
     */
    public void send(Long approverUserId, String requesterId, String measureTitle, ComApprovalTypeCode requestType) {
        Set<Long> userIds = new HashSet<>();
        userIds.add(approverUserId);
        Long requesterIdLong = UserIdParseUtil.parseLongOrNull(requesterId);
        if (requesterIdLong != null) {
            userIds.add(requesterIdLong);
        }
        Map<Long, User> userMap = userQueryPort.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));
        sendInternal(approverUserId, requesterIdLong, measureTitle, requestType, userMap);
    }

    /**
     * 일배치 등 여러 승인 건에 대한 메일을 한 번에 발송.
     * 승인자/요청자 User는 한 번에 조회하여 Map으로 캐싱.
     */
    public void sendForPendingApprovals(List<PendingApprovalItem> items) {
        if (items == null || items.isEmpty()) {
            return;
        }
        Set<Long> userIds = new HashSet<>();
        for (PendingApprovalItem item : items) {
            if (item.getCurrentApproverUserId() != null) {
                userIds.add(item.getCurrentApproverUserId());
            }
            Long requesterIdLong = UserIdParseUtil.parseLongOrNull(item.getRequesterId());
            if (requesterIdLong != null) {
                userIds.add(requesterIdLong);
            }
        }
        if (userIds.isEmpty()) {
            return;
        }
        Map<Long, User> userMap = userQueryPort.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));

        for (PendingApprovalItem item : items) {
            Long approverUserId = item.getCurrentApproverUserId();
            if (approverUserId == null) {
                continue;
            }
            Long requesterIdLong = UserIdParseUtil.parseLongOrNull(item.getRequesterId());
            ComApprovalTypeCode requestType;
            try {
                requestType = ComApprovalTypeCode.fromCode(item.getApprovalTypeCode());
            } catch (Exception e) {
                log.warn("[Mail] Unknown approval type for batch mail. approvalId={}, type={}",
                        item.getMeasureApprovalId(), item.getApprovalTypeCode());
                continue;
            }
            try {
                sendInternal(approverUserId, requesterIdLong, item.getMeasureName(), requestType, userMap);
            } catch (Exception e) {
                log.error("[Mail] 승인 요청 메일 발송 실패: approvalId={}", item.getMeasureApprovalId(), e);
            }
        }
    }

    /**
     * 레벨 상향 승인 요청 메일 발송 (2.1 승인 요청 규격).
     * IL1: To=PMO, CC=Controller·Module Leader / IL2~IL4: To=Controller, CC=Module Leader·PMO.
     * 제목: [LG WinX] [TRACKING_ID] ILn 승인 요청.
     */
    public void sendLevelUpApprovalRequest(NodeMeasure measure, String requesterId, LevelApprovalProcess process) {
        List<Long> toUserIds = resolveLevelUpToUserIds(measure, process);
        List<Long> ccUserIds = resolveLevelUpCcUserIds(measure, process);
        if (toUserIds.isEmpty()) {
            log.warn("[Mail] 레벨상향 승인 요청 메일 발송 생략: To 수신자 없음. measureId={}, process={}", measure.getId(), process.getLevelName());
            return;
        }
        String subject = LEVEL_UP_MAIL_SUBJECT_PREFIX + measure.getTrackingId() + "] " + process.getLevelName() + LEVEL_UP_MAIL_SUBJECT_SUFFIX;
        String levelStageDescription = process.getStageDescription();
        String myApprovalsLink = (appBaseUrl != null && !appBaseUrl.isBlank()) ? appBaseUrl.trim() : null;

        Set<Long> userIdsForNames = new HashSet<>(toUserIds);
        userIdsForNames.addAll(ccUserIds);
        Long requesterIdLong = UserIdParseUtil.parseLongOrNull(requesterId);
        if (requesterIdLong != null) {
            userIdsForNames.add(requesterIdLong);
        }
        Map<Long, User> userMap = userQueryPort.findAllById(userIdsForNames).stream()
                .collect(Collectors.toMap(User::getId, u -> u));
        User firstToUser = toUserIds.isEmpty() ? null : userMap.get(toUserIds.get(0));
        User requester = requesterIdLong != null ? userMap.get(requesterIdLong) : null;
        String recipientName = firstToUser != null && firstToUser.getName() != null && !firstToUser.getName().isBlank()
                ? firstToUser.getName() : LEVEL_UP_MAIL_FALLBACK_RECIPIENT_NAME;
        String requesterName = requester != null && requester.getName() != null && !requester.getName().isBlank()
                ? requester.getName() : LEVEL_UP_MAIL_FALLBACK_REQUESTER_NAME;

        LevelUpApprovalMailDto dto = LevelUpApprovalMailDto.builder()
                .recipientName(recipientName)
                .requesterName(requesterName)
                .measureTitle(measure.getName())
                .requestDate(AppClock.nowDateTime().format(REQUEST_DATE_FORMAT))
                .levelStageDescription(levelStageDescription)
                .myApprovalsLink(myApprovalsLink)
                .trackingId(measure.getTrackingId())
                .build();
        sendTemplateMailUseCase.sendToUserIds(toUserIds, ccUserIds.isEmpty() ? null : ccUserIds, subject, MailTemplate.LEVEL_UP_APPROVAL_REQUEST, dto);
    }

    /**
     * 레벨 상향 <b>최종</b> 승인 완료 메일 (2.2 규격).
     * To=Measure Owner, CC=Controller·Module Leader·PMO(Owner와 동일 userId는 CC 제외).
     * 제목: {@code [LG WinX] [TRACKING_ID] ILn 승인 완료}.
     */
    public void sendLevelUpApprovalComplete(NodeMeasure measure, String toMeasureLevelCode) {
        Long ownerId = measure.getMeasureOwnerId();
        if (ownerId == null) {
            log.warn("[Mail] 레벨상향 승인 완료 메일 생략: Measure Owner 없음. measureId={}", measure.getId());
            return;
        }
        LevelApprovalProcess process = LevelApprovalProcess.fromLevelCode(toMeasureLevelCode);
        if (process == null) {
            log.warn("[Mail] 레벨상향 승인 완료 메일 생략: 알 수 없는 toMeasureLevelCode={}", toMeasureLevelCode);
            return;
        }
        MeasureLevelCode approvedLevel;
        try {
            approvedLevel = MeasureLevelCode.fromCode(toMeasureLevelCode);
        } catch (IllegalArgumentException e) {
            log.warn("[Mail] 레벨상향 승인 완료 메일 생략: code={}", toMeasureLevelCode);
            return;
        }

        LinkedHashSet<Long> ccIds = new LinkedHashSet<>();
        Long ctrl = MeasureApproverRole.CONTROLLER.getApproverId(measure);
        Long ml = MeasureApproverRole.MODULE_LEADER.getApproverId(measure);
        Long pmo = MeasureApproverRole.PMO.getApproverId(measure);
        if (ctrl != null && !ctrl.equals(ownerId)) {
            ccIds.add(ctrl);
        }
        if (ml != null && !ml.equals(ownerId)) {
            ccIds.add(ml);
        }
        if (pmo != null && !pmo.equals(ownerId)) {
            ccIds.add(pmo);
        }

        User owner = userQueryPort.findById(ownerId).orElse(null);
        String recipientName = (owner != null && owner.getName() != null && !owner.getName().isBlank())
                ? owner.getName() : LEVEL_UP_MAIL_FALLBACK_REQUESTER_NAME;

        String completedSummary = process.getLevelName() + " 승인 완료";
        String nextStageSummary = switch (approvedLevel) {
            case IL1 -> "IL2 단계가 활성화되었습니다.";
            case IL2 -> "IL3 단계가 활성화되었습니다.";
            case IL3 -> "IL4 단계가 활성화되었습니다.";
            default -> null;
        };

        String processLink = null;
        if (appBaseUrl != null && !appBaseUrl.isBlank()) {
            String base = appBaseUrl.trim();
            if (base.endsWith("/")) {
                base = base.substring(0, base.length() - 1);
            }
            processLink = base + "/measure/" + measure.getId() + "/process";
        }

        String subject = LEVEL_UP_COMPLETE_SUBJECT_PREFIX + measure.getTrackingId() + "] " + process.getLevelName() + " 승인 완료";

        LevelUpApprovalCompleteMailDto dto = LevelUpApprovalCompleteMailDto.builder()
                .recipientName(recipientName)
                .measureTitle(measure.getName())
                .trackingId(measure.getTrackingId())
                .completedSummary(completedSummary)
                .nextStageSummary(nextStageSummary)
                .processScreenLink(processLink)
                .build();

        List<Long> ccList = ccIds.isEmpty() ? null : new ArrayList<>(ccIds);
        sendTemplateMailUseCase.sendToUserIds(List.of(ownerId), ccList, subject, MailTemplate.LEVEL_UP_APPROVAL_COMPLETE, dto);
    }

    /** IL1: To=PMO / IL2~IL4: To=Controller */
    private static List<Long> resolveLevelUpToUserIds(NodeMeasure measure, LevelApprovalProcess process) {
        Long id = process.getSequence().get(0).getApproverId(measure);
        return id != null ? List.of(id) : List.of();
    }

    /** IL1: CC=Controller, Module Leader / IL2~IL4: CC=Module Leader, PMO (null 제외) */
    private static List<Long> resolveLevelUpCcUserIds(NodeMeasure measure, LevelApprovalProcess process) {
        if (process == LevelApprovalProcess.IL1) {
            List<Long> cc = new ArrayList<>();
            Long c = MeasureApproverRole.CONTROLLER.getApproverId(measure);
            Long ml = MeasureApproverRole.MODULE_LEADER.getApproverId(measure);
            if (c != null) cc.add(c);
            if (ml != null) cc.add(ml);
            return cc;
        }
        List<Long> cc = new ArrayList<>();
        Long ml = MeasureApproverRole.MODULE_LEADER.getApproverId(measure);
        Long pmo = MeasureApproverRole.PMO.getApproverId(measure);
        if (ml != null) cc.add(ml);
        if (pmo != null) cc.add(pmo);
        return cc;
    }

    /**
     * 승인 독촉 메일 발송. (승인자, 사업) 단위로 미처리 Measure 목록을 요약해 1통 발송.
     * 결재자 미존재 또는 이메일 없으면 로그만 남기고 생략.
     */
    public void sendReminderMail(Long approverUserId, List<String> measureTrackingIds) {
        if (approverUserId == null || measureTrackingIds == null || measureTrackingIds.isEmpty()) {
            return;
        }
        User approver = userQueryPort.findById(approverUserId).orElse(null);
        if (approver == null || approver.getEmail() == null || approver.getEmail().isBlank()) {
            log.warn("[Mail] 승인 독촉 메일 발송 생략: 결재자 미존재 또는 이메일 없음. approverUserId={}", approverUserId);
            return;
        }
        String approverName = (approver.getName() != null && !approver.getName().isBlank()) ? approver.getName() : "";
        String measureIdListText = measureTrackingIds.stream().collect(Collectors.joining(", "));
        ApprovalReminderMailDto mailData = ApprovalReminderMailDto.builder()
                .approverName(approverName)
                .measureIdListText(measureIdListText)
                .build();
        sendTemplateMailUseCase.send(approver.getEmail(), MailTemplate.APPROVAL_REMINDER, mailData);
    }

    private void sendInternal(Long approverUserId,
                              Long requesterIdLong,
                              String measureTitle,
                              ComApprovalTypeCode requestType,
                              Map<Long, User> userMap) {
        User approver = userMap.get(approverUserId);
        if (approver == null || approver.getEmail() == null || approver.getEmail().isBlank()) {
            log.warn("[Mail] 승인 요청 메일 발송 생략: 결재자 미존재 또는 이메일 없음. approverUserId={}, requestType={}",
                    approverUserId, requestType);
            return;
        }
        String approverName = (approver.getName() != null && !approver.getName().isBlank()) ? approver.getName() : "";
        User requester = requesterIdLong != null ? userMap.get(requesterIdLong) : null;
        String requesterName = (requester != null && requester.getName() != null && !requester.getName().isBlank())
                ? requester.getName() : "";
        String requestDate = AppClock.nowDateTime().format(REQUEST_DATE_FORMAT);

        ApprovalMailDto mailData = ApprovalMailDto.builder()
                .approverName(approverName)
                .requesterName(requesterName)
                .requestType(requestType)
                .measureTitle(measureTitle)
                .requestDate(requestDate)
                .build();
        sendTemplateMailUseCase.send(approver.getEmail(), MailTemplate.APPROVAL, mailData);
    }
}

