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
import com.lge.winx.mail.dto.AuthorityTransferApprovalCompleteMailDto;
import com.lge.winx.mail.dto.AuthorityTransferRequestMailDto;
import com.lge.winx.mail.dto.DropRequestMailDto;
import com.lge.winx.mail.dto.ApprovalReminderMailDto;
import com.lge.winx.mail.dto.LevelUpApprovalCompleteMailDto;
import com.lge.winx.mail.dto.LevelUpApprovalCanceledMailDto;
import com.lge.winx.mail.dto.LevelUpReReviewRequestMailDto;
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
import org.springframework.web.util.UriComponentsBuilder;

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
    private static final String MY_APPROVALS_TARGET_URL = "/my-approvals";

    @Value("${app.base-url:}")
    private String appBaseUrl;
    @Value("${app.email-url:}")
    private String appEmailUrl;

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
        sendInternal(approverUserId, requesterIdLong, null, measureTitle, requestType, userMap);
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
            sendInternal(approverUserId, requesterIdLong, item.getNodeBusinessId(), item.getMeasureName(), requestType, userMap);
        }
    }

    /**
     * 레벨 상향 승인 요청 메일 (2.1).
     * To=해당 단계 실제 승인자 1인만, 참조 없음.
     */
    public void sendLevelUpApprovalRequest(NodeMeasure measure, String requesterId, LevelApprovalProcess process,
                                           Long currentApproverUserId) {
        if (currentApproverUserId == null) {
            log.warn("[Mail] 레벨상향 승인 요청 메일 생략: 승인자 없음 measureId={}, process={}", measure.getId(), process.getLevelName());
            return;
        }
        List<Long> toUserIds = List.of(currentApproverUserId);
        String subject = LEVEL_UP_MAIL_SUBJECT_PREFIX + measure.getTrackingId() + "] " + process.getLevelName() + LEVEL_UP_MAIL_SUBJECT_SUFFIX;
        String levelStageDescription = process.getStageDescription();
        String myApprovalsLink = buildMyApprovalsLink(measure.getNodeBusinessId());

        Set<Long> userIdsForNames = new HashSet<>(toUserIds);
        Long requesterIdLong = UserIdParseUtil.parseLongOrNull(requesterId);
        if (requesterIdLong != null) {
            userIdsForNames.add(requesterIdLong);
        }
        Map<Long, User> userMap = userQueryPort.findAllById(userIdsForNames).stream()
                .collect(Collectors.toMap(User::getId, u -> u));
        User approverUser = userMap.get(currentApproverUserId);
        User requester = requesterIdLong != null ? userMap.get(requesterIdLong) : null;
        String recipientName = approverUser != null && approverUser.getName() != null && !approverUser.getName().isBlank()
                               ? approverUser.getName() : LEVEL_UP_MAIL_FALLBACK_RECIPIENT_NAME;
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
        log.info("[Mail][LEVEL_UP_REQUEST] sending nodeMeasureId={} trackingId={} approverUserId={} toLevelCode={} requesterId={}",
                measure.getId(), measure.getTrackingId(), currentApproverUserId, process.getLevelCode(), requesterId);
        sendTemplateMailUseCase.sendToUserIds(toUserIds, null, subject, MailTemplate.LEVEL_UP_APPROVAL_REQUEST, dto);
    }

    /**
     * 레벨 상향 <b>최종</b> 승인 완료 메일 (2.2 규격).
     * To=Measure Owner, CC 없음.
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

        String processLink = buildMeasureProcessLink(measure.getNodeBusinessId(), measure.getId());

        String subject = LEVEL_UP_COMPLETE_SUBJECT_PREFIX + measure.getTrackingId() + "] " + process.getLevelName() + " 승인 완료";

        LevelUpApprovalCompleteMailDto dto = LevelUpApprovalCompleteMailDto.builder()
                .recipientName(recipientName)
                .measureTitle(measure.getName())
                .trackingId(measure.getTrackingId())
                .completedSummary(completedSummary)
                .nextStageSummary(nextStageSummary)
                .processScreenLink(processLink)
                .build();

        log.info("[Mail][LEVEL_UP_COMPLETE] sending nodeMeasureId={} trackingId={} ownerId={} toLevelCode={}",
                measure.getId(), measure.getTrackingId(), ownerId, toMeasureLevelCode);
        sendTemplateMailUseCase.sendToUserIds(List.of(ownerId), null, subject, MailTemplate.LEVEL_UP_APPROVAL_COMPLETE, dto);
    }

    /**
     * 레벨 상향 반려(재검토) 메일 (2.3 규격).
     * To=Measure Owner, CC 없음.
     * 제목: {@code [LG WinX] [TRACKING_ID] ILn 재검토 요청}.
     */
    public void sendLevelUpReReviewRequest(NodeMeasure measure, String toMeasureLevelCode, String comment) {
        Long ownerId = measure.getMeasureOwnerId();
        if (ownerId == null) {
            log.warn("[Mail] 레벨상향 재검토 요청 메일 생략: Measure Owner 없음. measureId={}", measure.getId());
            return;
        }
        LevelApprovalProcess process = LevelApprovalProcess.fromLevelCode(toMeasureLevelCode);
        if (process == null) {
            log.warn("[Mail] 레벨상향 재검토 요청 메일 생략: 알 수 없는 toMeasureLevelCode={}", toMeasureLevelCode);
            return;
        }

        User owner = userQueryPort.findById(ownerId).orElse(null);
        String recipientName = (owner != null && owner.getName() != null && !owner.getName().isBlank())
                               ? owner.getName() : LEVEL_UP_MAIL_FALLBACK_REQUESTER_NAME;

        String processLink = buildMeasureProcessLink(measure.getNodeBusinessId(), measure.getId());
        String subject = LEVEL_UP_COMPLETE_SUBJECT_PREFIX + measure.getTrackingId() + "] "
                + process.getLevelName() + " 재검토 요청";

        String reason = comment != null && !comment.isBlank() ? comment : "";
        LevelUpReReviewRequestMailDto dto = LevelUpReReviewRequestMailDto.builder()
                .recipientName(recipientName)
                .measureTitle(measure.getName())
                .trackingId(measure.getTrackingId())
                .levelName(process.getLevelName())
                .reasonComment(reason)
                .processScreenLink(processLink)
                .build();

        log.info("[Mail][LEVEL_UP_RE_REVIEW] sending nodeMeasureId={} trackingId={} ownerId={} toLevelCode={}",
                measure.getId(), measure.getTrackingId(), ownerId, toMeasureLevelCode);
        sendTemplateMailUseCase.sendToUserIds(List.of(ownerId), null, subject, MailTemplate.LEVEL_UP_RE_REVIEW_REQUEST, dto);
    }

    /**
     * 레벨 상향 <b>승인 취소</b> 메일 (IL2 순차: 선행 승인자가 취소한 경우).
     * 재검토(반려) 메일과 구분. To=Owner, CC 없음.
     * 제목: {@code [LG WinX] [TRACKING_ID] ILn 승인 취소}.
     */
    public void sendLevelUpApprovalCanceledNotify(NodeMeasure measure, String toMeasureLevelCode, String comment) {
        Long ownerId = measure.getMeasureOwnerId();
        if (ownerId == null) {
            log.warn("[Mail] 레벨상향 승인 취소 메일 생략: Measure Owner 없음. measureId={}", measure.getId());
            return;
        }
        LevelApprovalProcess process = LevelApprovalProcess.fromLevelCode(toMeasureLevelCode);
        if (process == null) {
            log.warn("[Mail] 레벨상향 승인 취소 메일 생략: toMeasureLevelCode={}", toMeasureLevelCode);
            return;
        }
        User owner = userQueryPort.findById(ownerId).orElse(null);
        String recipientName = (owner != null && owner.getName() != null && !owner.getName().isBlank())
                               ? owner.getName() : LEVEL_UP_MAIL_FALLBACK_REQUESTER_NAME;
        String subject = LEVEL_UP_COMPLETE_SUBJECT_PREFIX + measure.getTrackingId() + "] "
                + process.getLevelName() + " 승인 취소";
        String reason = comment != null && !comment.isBlank() ? comment : "";
        LevelUpApprovalCanceledMailDto dto = LevelUpApprovalCanceledMailDto.builder()
                .recipientName(recipientName)
                .measureTitle(measure.getName())
                .trackingId(measure.getTrackingId())
                .levelName(process.getLevelName())
                .reasonComment(reason)
                .processScreenLink(buildMeasureProcessLink(measure.getNodeBusinessId(), measure.getId()))
                .build();
        log.info("[Mail][LEVEL_UP_APPROVAL_CANCELED] sending nodeMeasureId={} trackingId={} ownerId={} toLevelCode={}",
                measure.getId(), measure.getTrackingId(), ownerId, toMeasureLevelCode);
        sendTemplateMailUseCase.sendToUserIds(List.of(ownerId), null, subject, MailTemplate.LEVEL_UP_APPROVAL_CANCELED, dto);
    }

    /**
     * Drop 승인 요청 메일 (3.1).
     * To=결재자(PMO) 1인만, 참조 없음.
     */
    public void sendDropRequestNotify(NodeMeasure measure, String dropReason) {
        Long pmoId = MeasureApproverRole.PMO.getApproverId(measure);
        if (pmoId == null) {
            log.warn("[Mail] Drop 요청 메일 생략: PMO 없음 measureId={}", measure.getId());
            return;
        }
        String trackingId = measure.getTrackingId() != null && !measure.getTrackingId().isBlank()
                ? measure.getTrackingId()
                : String.valueOf(measure.getId());
        String subject = LEVEL_UP_COMPLETE_SUBJECT_PREFIX + trackingId + "] Drop 요청";
        String myApprovalsLink = buildMyApprovalsLink(measure.getNodeBusinessId());
        String reason = dropReason != null ? dropReason : "";
        DropRequestMailDto dto = DropRequestMailDto.builder()
                .measureName(measure.getName())
                .measureTrackingId(trackingId)
                .dropReasonComment(reason)
                .myApprovalsLink(myApprovalsLink)
                .build();
        log.info("[Mail][DROP_REQUEST] sending nodeMeasureId={} trackingId={} approverPmoId={}",
                measure.getId(), trackingId, pmoId);
        sendTemplateMailUseCase.sendToUserIds(List.of(pmoId), null, subject, MailTemplate.DROP_REQUEST, dto);
    }

    /**
     * 권한 이관 승인 요청 메일 (4.1).
     * To=결재자(PMO) 1인만, 참조 없음.
     */
    public void sendAuthorityTransferRequestNotify(NodeMeasure measure, Long toOwnerUserId, String comment) {
        Long pmoId = MeasureApproverRole.PMO.getApproverId(measure);
        if (pmoId == null) {
            log.warn("[Mail] 권한 이관 요청 메일 생략: PMO 없음 measureId={}", measure.getId());
            return;
        }
        String trackingId = measure.getTrackingId() != null && !measure.getTrackingId().isBlank()
                ? measure.getTrackingId()
                : String.valueOf(measure.getId());
        String subject = LEVEL_UP_COMPLETE_SUBJECT_PREFIX + trackingId + "] 권한 이관 요청";
        String targetName = "";
        if (toOwnerUserId != null) {
            targetName = userQueryPort.findById(toOwnerUserId)
                    .map(u -> u.getName() != null && !u.getName().isBlank() ? u.getName() : "")
                    .orElse("");
        }
        if (targetName.isEmpty() && toOwnerUserId != null) {
            targetName = String.valueOf(toOwnerUserId);
        }
        String myApprovalsLink = buildMyApprovalsLink(measure.getNodeBusinessId());
        String reason = comment != null ? comment : "";
        AuthorityTransferRequestMailDto dto = AuthorityTransferRequestMailDto.builder()
                .measureName(measure.getName())
                .measureTrackingId(trackingId)
                .transferTargetName(targetName)
                .transferReasonComment(reason)
                .myApprovalsLink(myApprovalsLink)
                .build();
        log.info("[Mail][AUTHORITY_TRANSFER_REQUEST] sending nodeMeasureId={} trackingId={} approverPmoId={} toOwnerUserId={}",
                measure.getId(), trackingId, pmoId, toOwnerUserId);
        sendTemplateMailUseCase.sendToUserIds(List.of(pmoId), null, subject, MailTemplate.AUTHORITY_TRANSFER_REQUEST, dto);
    }

    /**
     * 권한 이관 승인 완료 메일 (4.2).
     * To=기존 Owner·변경 후 Owner(중복 제외), CC 없음.
     */
    public void sendAuthorityTransferApprovalComplete(NodeMeasure measure, Long fromOwnerUserId, Long toOwnerUserId) {
        LinkedHashSet<Long> toIds = new LinkedHashSet<>();
        if (fromOwnerUserId != null) {
            toIds.add(fromOwnerUserId);
        }
        if (toOwnerUserId != null) {
            toIds.add(toOwnerUserId);
        }
        if (toIds.isEmpty()) {
            log.warn("[Mail] 권한 이관 승인 완료 메일 생략: 수신자 없음 measureId={}", measure.getId());
            return;
        }
        String trackingId = measure.getTrackingId() != null && !measure.getTrackingId().isBlank()
                ? measure.getTrackingId()
                : String.valueOf(measure.getId());
        String subject = LEVEL_UP_COMPLETE_SUBJECT_PREFIX + trackingId + "] 권한 이관 승인 완료";
        String newOwnerName = "";
        if (toOwnerUserId != null) {
            newOwnerName = userQueryPort.findById(toOwnerUserId)
                    .map(u -> u.getName() != null && !u.getName().isBlank() ? u.getName() : "")
                    .orElse("");
        }
        if (newOwnerName.isEmpty() && toOwnerUserId != null) {
            newOwnerName = String.valueOf(toOwnerUserId);
        }
        AuthorityTransferApprovalCompleteMailDto dto = AuthorityTransferApprovalCompleteMailDto.builder()
                .measureName(measure.getName())
                .measureTrackingId(trackingId)
                .newOwnerName(newOwnerName)
                .processScreenLink(buildMeasureProcessLink(measure.getNodeBusinessId(), measure.getId()))
                .build();
        log.info("[Mail][AUTHORITY_TRANSFER_COMPLETE] sending nodeMeasureId={} trackingId={} fromOwnerUserId={} toOwnerUserId={} recipients={}",
                measure.getId(), trackingId, fromOwnerUserId, toOwnerUserId, toIds);
        sendTemplateMailUseCase.sendToUserIds(new ArrayList<>(toIds), null, subject,
                MailTemplate.AUTHORITY_TRANSFER_APPROVAL_COMPLETE, dto);
    }

    private String buildMeasureProcessLink(Long nodeBusinessId, Long nodeMeasureId) {
        if (nodeBusinessId == null || nodeMeasureId == null) {
            return null;
        }
        return buildMailRedirectLink(
                "/business/" + nodeBusinessId + "/workbook/measures/" + nodeMeasureId + "/process");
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
        List<String> toEmails = resolveUserEmails(approver);
        if (toEmails.isEmpty()) {
            log.warn("[Mail] 승인 독촉 메일 발송 생략: 결재자 미존재 또는 이메일 없음. approverUserId={}", approverUserId);
            return;
        }
        String approverName = (approver.getName() != null && !approver.getName().isBlank()) ? approver.getName() : "";
        String measureIdListText = measureTrackingIds.stream().collect(Collectors.joining(", "));
        ApprovalReminderMailDto mailData = ApprovalReminderMailDto.builder()
                .approverName(approverName)
                .measureIdListText(measureIdListText)
                .myApprovalsLink(buildMyApprovalsLink(null))
                .build();
        log.info("[Mail][APPROVAL_REMINDER] sending approverUserId={} trackingIds={}",
                approverUserId, measureTrackingIds);
        sendTemplateMailUseCase.send(toEmails, null, MailTemplate.APPROVAL_REMINDER, mailData);
    }

    private void sendInternal(Long approverUserId,
                              Long requesterIdLong,
                              Long nodeBusinessId,
                              String measureTitle,
                              ComApprovalTypeCode requestType,
                              Map<Long, User> userMap) {
        User approver = userMap.get(approverUserId);
        List<String> toEmails = resolveUserEmails(approver);
        if (toEmails.isEmpty()) {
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
                .myApprovalsLink(buildMyApprovalsLink(nodeBusinessId))
                .build();
        log.info("[Mail][APPROVAL] sending approverUserId={} requestType={} nodeBusinessId={} measureTitle={}",
                approverUserId, requestType, nodeBusinessId, measureTitle);
        sendTemplateMailUseCase.send(toEmails, null, MailTemplate.APPROVAL, mailData);
    }

    private String buildMyApprovalsLink(Long nodeBusinessId) {
        if (nodeBusinessId != null) {
            return buildMailRedirectLink("/business/" + nodeBusinessId + "/approvals/my-approvals");
        }
        return buildMailRedirectLink(MY_APPROVALS_TARGET_URL);
    }

    private String buildMailRedirectLink(String targetUrl) {
        if (targetUrl == null || targetUrl.isBlank()) {
            return null;
        }

        if (appEmailUrl != null && !appEmailUrl.isBlank()) {
            return UriComponentsBuilder.fromUriString(appEmailUrl.trim())
                    .queryParam("targetUrl", targetUrl)
                    .build()
                    .toUriString();
        }

        if (appBaseUrl == null || appBaseUrl.isBlank()) {
            return null;
        }
        String base = appBaseUrl.trim();
        if (base.endsWith("/") && targetUrl.startsWith("/")) {
            return base.substring(0, base.length() - 1) + targetUrl;
        }
        if (!base.endsWith("/") && !targetUrl.startsWith("/")) {
            return base + "/" + targetUrl;
        }
        return base + targetUrl;
    }

    private List<String> resolveUserEmails(User user) {
        if (user == null) {
            return List.of();
        }
        return java.util.stream.Stream.of(user.getEmail(), user.getSecondaryEmail())
                .filter(email -> email != null && !email.isBlank())
                .map(String::trim)
                .distinct()
                .toList();
    }
}

