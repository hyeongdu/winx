package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.biz.alarm.application.dto.ApprovalReminderAlarmNotifyCommand;
import com.lge.winx.biz.alarm.application.port.ApprovalReminderAlarmNotifyUseCase;
import com.lge.winx.biz.measure.approval.application.component.ApprovalRequestMailSender;
import com.lge.winx.biz.measure.approval.application.dto.PendingApprovalItem;
import com.lge.winx.biz.measure.approval.application.enums.LevelApprovalProcess;
import com.lge.winx.biz.measure.approval.application.port.ApprovalDailyMailUseCase;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalDailyQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.lge.winx.common.constants.SystemConstant.SYSTEM_ID;

/**
 * 레벨상향 승인 요청 일배치 메일/알림 발송 Service.
 * <p>
 * 스케줄러에서 매일 1회 호출되며, 요청(REQUEST) 상태인 레벨상향(LEVEL_UP) 승인 건에 대해서만
 * 건당 1통 메일(초기 요청과 동일 To/CC/제목) 및 승인자·사업별 독촉 알림 발송.
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ApprovalDailyMailService implements ApprovalDailyMailUseCase {

    private final ApprovalRequestMailSender approvalRequestMailSender;
    private final MeasureApprovalDailyQueryPort measureApprovalDailyQueryPort;
    private final ApprovalReminderAlarmNotifyUseCase approvalReminderAlarmNotifyUseCase;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;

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

        // 1) 건당 메일 발송 (레벨상향은 초기 요청과 동일 To/CC/제목 포맷)
        sendMailPerItem(pendingApprovals);
        // 2) 승인자·사업별 독촉 알림 (기존처럼 (approver, business)당 1건)
        sendReminderAlarmsGroupedByApprover(pendingApprovals);

        log.info("[ApprovalDailyMail] Daily approval mail job finished");
    }

    /** 건당 1통 메일 (일배치는 레벨상향만 대상, 초기 요청과 동일 To/CC/제목) */
    private void sendMailPerItem(List<PendingApprovalItem> pendingApprovals) {
        for (PendingApprovalItem item : pendingApprovals) {
            if (item.getToMeasureLevelCode() == null || item.getToMeasureLevelCode().isBlank()) {
                log.warn("[ApprovalDailyMail] toMeasureLevelCode missing, skip mail. measureApprovalId={}", item.getMeasureApprovalId());
                continue;
            }
            LevelApprovalProcess process = LevelApprovalProcess.fromLevelCode(item.getToMeasureLevelCode());
            if (process == null) {
                log.warn("[ApprovalDailyMail] LevelApprovalProcess not found for code={}, skip mail. measureApprovalId={}", item.getToMeasureLevelCode(), item.getMeasureApprovalId());
                continue;
            }
            NodeMeasure measure = nodeMeasureQueryPort.findById(item.getNodeMeasureId()).orElse(null);
            if (measure == null) {
                log.warn("[ApprovalDailyMail] NodeMeasure not found, skip mail. nodeMeasureId={}", item.getNodeMeasureId());
                continue;
            }
            if (item.getCurrentApproverUserId() == null) {
                log.warn("[ApprovalDailyMail] currentApproverUserId missing, skip mail. measureApprovalId={}", item.getMeasureApprovalId());
                continue;
            }
            log.info("[ApprovalDailyMail] sending mail measureApprovalId={} nodeMeasureId={} trackingId={} approverUserId={} toLevel={}",
                    item.getMeasureApprovalId(), item.getNodeMeasureId(), measure.getTrackingId(),
                    item.getCurrentApproverUserId(), item.getToMeasureLevelCode());
            approvalRequestMailSender.sendLevelUpApprovalRequest(measure, item.getRequesterId(), process,
                    item.getCurrentApproverUserId());
        }
    }

    /** 승인자·사업별로 그룹핑하여 독촉 알림만 발송 (메일은 건당으로 위에서 처리) */
    private void sendReminderAlarmsGroupedByApprover(List<PendingApprovalItem> pendingApprovals) {
        Map<Long, List<PendingApprovalItem>> itemsByApprover = pendingApprovals.stream()
                .filter(item -> item.getCurrentApproverUserId() != null)
                .collect(Collectors.groupingBy(PendingApprovalItem::getCurrentApproverUserId));

        itemsByApprover.forEach((approverId, items) -> {
            Map<Long, List<PendingApprovalItem>> itemsByBusiness = items.stream()
                    .filter(item -> item.getNodeBusinessId() != null)
                    .collect(Collectors.groupingBy(PendingApprovalItem::getNodeBusinessId));

            itemsByBusiness.forEach((nodeBusinessId, businessItems) -> {
                List<String> trackingIds = businessItems.stream()
                        .map(PendingApprovalItem::getMeasureTrackingId)
                        .distinct()
                        .toList();
                if (trackingIds.isEmpty()) {
                    return;
                }
                ApprovalReminderAlarmNotifyCommand command = ApprovalReminderAlarmNotifyCommand.builder()
                        .nodeBusinessId(nodeBusinessId)
                        .measureTrackingIds(trackingIds)
                        .receiverId(String.valueOf(approverId))
                        .regId(SYSTEM_ID)
                        .build();
                approvalReminderAlarmNotifyUseCase.notify(command);
            });
        });
    }
}

