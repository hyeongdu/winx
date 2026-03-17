package com.lge.winx.biz.measure.approval.application.component;

import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.account.util.UserIdParseUtil;
import com.lge.winx.biz.measure.approval.application.dto.PendingApprovalItem;
import com.lge.winx.common.enums.ComApprovalTypeCode;
import com.lge.winx.mail.application.port.SendTemplateMailUseCase;
import com.lge.winx.mail.dto.ApprovalMailDto;
import com.lge.winx.mail.dto.ApprovalReminderMailDto;
import com.lge.winx.mail.enums.MailTemplate;
import com.lge.winx.shared.AppClock;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Collectors;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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

