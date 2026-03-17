package com.lge.winx.scheduler;

import com.lge.winx.biz.measure.approval.application.port.ApprovalDailyMailUseCase;
import com.lge.winx.biz.syslog.application.port.SystemLogCleanupUseCase;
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

    private final SystemLogCleanupUseCase systemLogCleanupUseCase;
    private final ApprovalDailyMailUseCase approvalDailyMailUseCase;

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
}

