package com.lge.winx.scheduler;

import com.lge.winx.biz.measure.approval.application.port.ApprovalDailyMailUseCase;
import com.lge.winx.biz.measure.submission.application.port.SubmissionDeadlineReminderMailUseCase;
import com.lge.winx.biz.syslog.application.port.SystemLogCleanupUseCase;
import com.lge.winx.common.application.port.DepartmentDailySyncUseCase;
import com.lge.winx.common.application.port.LegalEntityDailySyncUseCase;
import com.lge.winx.common.application.port.PositionDailySyncUseCase;
import com.lge.winx.iam.application.port.IamAuthorityApprovalSyncUseCase;
import com.lge.winx.iam.application.port.IamUserSyncOrchestratorUseCase;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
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

    @Value("${scheduler.global.jobs.iamUserSync.enabled:false}")
    private boolean iamUserSyncEnabled;

    @Value("${scheduler.global.jobs.iamAuthorityApprovalSync.enabled:false}")
    private boolean iamAuthorityApprovalSyncEnabled;

    private final SystemLogCleanupUseCase systemLogCleanupUseCase;
    private final ApprovalDailyMailUseCase approvalDailyMailUseCase;
    private final SubmissionDeadlineReminderMailUseCase submissionDeadlineReminderMailUseCase;
    private final DepartmentDailySyncUseCase departmentDailySyncUseCase;
    private final LegalEntityDailySyncUseCase legalEntityDailySyncUseCase;
    private final PositionDailySyncUseCase positionDailySyncUseCase;
    private final IamUserSyncOrchestratorUseCase iamUserSyncOrchestratorUseCase;
    private final IamAuthorityApprovalSyncUseCase iamAuthorityApprovalSyncUseCase;

    @PostConstruct
    public void globalSchedulerInit() {
        log.info("[Scheduler] systemLogCleanupEnabled={}", systemLogCleanupEnabled);
        log.info("[Scheduler] approvalDailyMailEnabled={}", approvalDailyMailEnabled);
        log.info("[Scheduler] submissionDeadlineReminderEnabled={}", submissionDeadlineReminderEnabled);
        log.info("[Scheduler] iamCommonCodeSyncEnabled={}", iamCommonCodeSyncEnabled);
        log.info("[Scheduler] iamUserSyncEnabled={}", iamUserSyncEnabled);
        log.info("[Scheduler] iamAuthorityApprovalSyncEnabled={}", iamAuthorityApprovalSyncEnabled);
    }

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
        // iamUserSync에서도 공통코드(부서/법인/직급) 동기화를 수행하므로, 필요 시에만 활성화한다.
        log.info("[Scheduler] triggerName=iamCommonCodeSync");
        departmentDailySyncUseCase.execute();
        legalEntityDailySyncUseCase.execute();
        positionDailySyncUseCase.execute();
    }

    @Scheduled(cron = "${scheduler.global.jobs.iamUserSync.cron}", zone = "${scheduler.global.zone}")
    public void iamUserSync() {
        if (!iamUserSyncEnabled) {
            return;
        }
        // 현재는 iamUserSync 단일 스케줄로도 처리 가능하며, 추후 운영 정책에 따라 iamCommonCodeSync와 선택적으로 사용한다.
        log.info("[Scheduler] triggerName=iamUserSync");
        iamUserSyncOrchestratorUseCase.execute();
    }

    @Scheduled(
            fixedDelayString = "${scheduler.global.jobs.iamAuthorityApprovalSync.delay:30000}",
            initialDelayString = "${scheduler.global.jobs.iamAuthorityApprovalSync.initialDelay:10000}"
    )
    @SchedulerLock(name = "iamAuthorityApprovalSync", lockAtMostFor = "3m", lockAtLeastFor = "5s")
    public void iamAuthorityApprovalSync() {
        if (!iamAuthorityApprovalSyncEnabled) {
            return;
        }
        log.info("[Scheduler] triggerName=iamAuthorityApprovalSync");
        iamAuthorityApprovalSyncUseCase.execute();
    }
}
