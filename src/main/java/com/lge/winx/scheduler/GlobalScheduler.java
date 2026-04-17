package com.lge.winx.scheduler;

import com.lge.winx.biz.measure.approval.application.port.ApprovalDailyMailUseCase;
import com.lge.winx.biz.measure.submission.application.port.SubmissionDeadlineReminderMailUseCase;
import com.lge.winx.biz.syslog.application.port.SystemLogCleanupUseCase;
import com.lge.winx.common.application.port.DepartmentDailySyncUseCase;
import com.lge.winx.common.application.port.LegalEntityDailySyncUseCase;
import com.lge.winx.common.application.port.PositionDailySyncUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class GlobalScheduler {

    @Value("${scheduler.global.jobs.systemLogCleanup.enabled:false}")
    private boolean systemLogCleanupEnabled;

    @Value("${scheduler.global.jobs.approvalDailyMail.enabled:false}")
    private boolean approvalDailyMailEnabled;

    @Value("${scheduler.global.jobs.submissionDeadlineReminder.enabled:false}")
    private boolean submissionDeadlineReminderEnabled;

    @Value("${scheduler.global.jobs.iamCommonCodeSync.enabled:false}")
    private boolean iamCommonCodeSyncEnabled;

    private final SystemLogCleanupUseCase systemLogCleanupUseCase;
    private final ApprovalDailyMailUseCase approvalDailyMailUseCase;
    private final SubmissionDeadlineReminderMailUseCase submissionDeadlineReminderMailUseCase;
    private final DepartmentDailySyncUseCase departmentDailySyncUseCase;
    private final LegalEntityDailySyncUseCase legalEntityDailySyncUseCase;
    private final PositionDailySyncUseCase positionDailySyncUseCase;

    @Scheduled(cron = "${scheduler.global.jobs.systemLogCleanup.cron}", zone = "${scheduler.global.zone}")
    public void systemLogCleanup() {
        if (!systemLogCleanupEnabled) {
            return;
        }
        log.info("[Scheduler] triggerName=systemLogCleanup");
        systemLogCleanupUseCase.execute();
    }

    @Scheduled(cron = "${scheduler.global.jobs.approvalDailyMail.cron}", zone = "${scheduler.global.zone}")
    public void approvalDailyMail() {
        if (!approvalDailyMailEnabled) {
            return;
        }
        log.info("[Scheduler] triggerName=approvalDailyMail");
        approvalDailyMailUseCase.execute();
    }

    @Scheduled(cron = "${scheduler.global.jobs.submissionDeadlineReminder.cron}", zone = "${scheduler.global.zone}")
    public void submissionDeadlineReminder() {
        if (!submissionDeadlineReminderEnabled) {
            return;
        }
        log.info("[Scheduler] triggerName=submissionDeadlineReminder");
        submissionDeadlineReminderMailUseCase.execute();
    }

    @Scheduled(cron = "${scheduler.global.jobs.iamCommonCodeSync.cron}", zone = "${scheduler.global.zone}")
    public void iamCommonCodeSync() {
        if (!iamCommonCodeSyncEnabled) {
            return;
        }
        log.info("[Scheduler] triggerName=iamCommonCodeSync");
        departmentDailySyncUseCase.execute();
        legalEntityDailySyncUseCase.execute();
        positionDailySyncUseCase.execute();
    }
}

