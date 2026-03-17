package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.biz.alarm.application.dto.ApprovalReminderAlarmNotifyCommand;
import com.lge.winx.biz.alarm.application.port.ApprovalReminderAlarmNotifyUseCase;
import com.lge.winx.biz.measure.approval.application.component.ApprovalRequestMailSender;
import com.lge.winx.biz.measure.approval.application.dto.PendingApprovalItem;
import com.lge.winx.biz.measure.approval.application.port.ApprovalDailyMailUseCase;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalDailyQueryPort;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.lge.winx.common.constants.SystemConstant.SYSTEM_ID;

/**
 * 승인 요청 상태 일배치 메일/알림 발송 Service.
 * <p>
 * 스케줄러에서 매일 1회 호출되며, 요청(REQUEST) 상태인 승인 건에 대해
 * 현재 승인자에게 메일 발송 및 승인 독촉 알림을 쌓는다.
 * 레벨상향(IL1→IL2 등) 순차 승인은 현재 차례 승인자만 대상으로 한다.
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ApprovalDailyMailService implements ApprovalDailyMailUseCase {

    /** 승인 요청 메일 발송 공통 컴포넌트 (배치 시 User 1회 조회) */
    private final ApprovalRequestMailSender approvalRequestMailSender;
    /** 요청 상태 승인 건·현재 승인자 조회 Port */
    private final MeasureApprovalDailyQueryPort measureApprovalDailyQueryPort;
    /** 승인 독촉 알림 발송 UseCase */
    private final ApprovalReminderAlarmNotifyUseCase approvalReminderAlarmNotifyUseCase;

    /**
     * 요청 상태 승인 건 조회 후 메일·알림 발송.
     */
    @Override
    @Transactional(readOnly = true)
    public void execute() {
        log.info("[ApprovalDailyMail] Daily approval mail job started");

        List<PendingApprovalItem> pendingApprovals = measureApprovalDailyQueryPort.findAllPendingApprovalsForDailyJob();
        if (pendingApprovals.isEmpty()) {
            log.info("[ApprovalDailyMail] No pending approvals found. Skip sending mails/alarms.");
            log.info("[ApprovalDailyMail] Daily approval mail job finished");
            return;
        }

        // 1) 승인자·사업별 독촉 알림 + 독촉 이메일 발송 (알람과 동일하게 (approver, business)당 1건)
        sendReminderAlarmsAndMailsGroupedByApprover(pendingApprovals);

        log.info("[ApprovalDailyMail] Daily approval mail job finished");
    }

    /**
     * 승인자·사업별로 pending 건을 그룹핑하여, 각 (승인자, 사업) 조합마다 미처리 Measure 목록으로 독촉 알림 + 독촉 이메일 전송.
     */
    private void sendReminderAlarmsAndMailsGroupedByApprover(List<PendingApprovalItem> pendingApprovals) {
        // 승인자(approverId)별로 pending 건 그룹핑
        Map<Long, List<PendingApprovalItem>> itemsByApprover = pendingApprovals.stream()
                .filter(item -> item.getCurrentApproverUserId() != null)
                .collect(Collectors.groupingBy(PendingApprovalItem::getCurrentApproverUserId));

        itemsByApprover.forEach((approverId, items) -> {
            // 해당 승인자 건들을 사업(nodeBusinessId)별로 다시 그룹핑 (알림/메일 1건당 사업 1개)
            Map<Long, List<PendingApprovalItem>> itemsByBusiness = items.stream()
                    .filter(item -> item.getNodeBusinessId() != null)
                    .collect(Collectors.groupingBy(PendingApprovalItem::getNodeBusinessId));

            itemsByBusiness.forEach((nodeBusinessId, businessItems) -> {
                // 해당 사업 내 미처리 Measure의 trackingId 목록 (중복 제거)
                List<String> trackingIds = businessItems.stream()
                        .map(PendingApprovalItem::getMeasureTrackingId)
                        .distinct()
                        .toList();
                if (trackingIds.isEmpty()) {
                    return;
                }
                // (승인자, 사업) 조합별 독촉 알림 전송
                ApprovalReminderAlarmNotifyCommand command = ApprovalReminderAlarmNotifyCommand.builder()
                        .nodeBusinessId(nodeBusinessId)
                        .measureTrackingIds(trackingIds)
                        .receiverId(String.valueOf(approverId))
                        .regId(SYSTEM_ID)
                        .build();
                try {
                    approvalReminderAlarmNotifyUseCase.notify(command);
                } catch (Exception e) {
                    log.error("[ApprovalDailyMail] Failed to send reminder alarm to approverId={}, nodeBusinessId={}", approverId, nodeBusinessId, e);
                }
                // (승인자, 사업) 조합별 승인 독촉 이메일 전송
                try {
                    approvalRequestMailSender.sendReminderMail(approverId, trackingIds);
                } catch (Exception e) {
                    log.error("[ApprovalDailyMail] Failed to send reminder mail to approverId={}, nodeBusinessId={}", approverId, nodeBusinessId, e);
                }
            });
        });
    }
}

