package com.lge.winx.common.scheduler;

import com.lge.winx.common.batch.GlobalBatchJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class GlobalScheduler {

    @Value("${scheduler.global.jobs.everyFiveSecondsAfterDone.enabled:false}")
    private boolean everyFiveSecondsAfterDoneEnabled;

    @Value("${scheduler.global.jobs.everyTenSecondsFixed.enabled:false}")
    private boolean everyTenSecondsFixedEnabled;

    @Value("${scheduler.global.jobs.startAfterDelay.enabled:false}")
    private boolean startAfterDelayEnabled;

    @Value("${scheduler.global.jobs.everySecond.enabled:false}")
    private boolean everySecondEnabled;

    @Value("${scheduler.global.jobs.everyMinute.enabled:false}")
    private boolean everyMinuteEnabled;

    @Value("${scheduler.global.jobs.everyFiveMinutes.enabled:false}")
    private boolean everyFiveMinutesEnabled;

    @Value("${scheduler.global.jobs.everyHour.enabled:false}")
    private boolean everyHourEnabled;

    @Value("${scheduler.global.jobs.everyDayAt9am.enabled:false}")
    private boolean everyDayAt9amEnabled;

    @Value("${scheduler.global.jobs.weekdayAt9am.enabled:false}")
    private boolean weekdayAt9amEnabled;

    @Value("${scheduler.global.jobs.everyMondayAt8am.enabled:false}")
    private boolean everyMondayAt8amEnabled;

    @Value("${scheduler.global.jobs.firstDayOfMonth.enabled:false}")
    private boolean firstDayOfMonthEnabled;

    @Value("${scheduler.global.jobs.firstDayOfYear.enabled:false}")
    private boolean firstDayOfYearEnabled;

    @Autowired(required = false)
    private GlobalBatchJob globalBatchJob;

    @Scheduled(fixedDelayString = "${scheduler.global.jobs.everyFiveSecondsAfterDone.fixedDelay:5000}")
    public void everyFiveSecondsAfterDone() {
        runIfEnabled(everyFiveSecondsAfterDoneEnabled, "everyFiveSecondsAfterDone");
    }

    @Scheduled(fixedRateString = "${scheduler.global.jobs.everyTenSecondsFixed.fixedRate:10000}")
    public void everyTenSecondsFixed() {
        runIfEnabled(everyTenSecondsFixedEnabled, "everyTenSecondsFixed");
    }

    @Scheduled(initialDelayString = "${scheduler.global.jobs.startAfterDelay.initialDelay:30000}", fixedRateString = "${scheduler.global.jobs.startAfterDelay.fixedRate:60000}")
    public void startAfterDelay() {
        runIfEnabled(startAfterDelayEnabled, "startAfterDelay");
    }

    @Scheduled(cron = "${scheduler.global.jobs.everySecond.cron:* * * * * *}", zone = "${scheduler.global.zone:Asia/Seoul}")
    public void everySecond() {
        runIfEnabled(everySecondEnabled, "everySecond");
    }

    @Scheduled(cron = "${scheduler.global.jobs.everyMinute.cron:0 * * * * *}", zone = "${scheduler.global.zone:Asia/Seoul}")
    public void everyMinute() {
        runIfEnabled(everyMinuteEnabled, "everyMinute");
    }

    @Scheduled(cron = "${scheduler.global.jobs.everyFiveMinutes.cron:0 0/5 * * * *}", zone = "${scheduler.global.zone:Asia/Seoul}")
    public void everyFiveMinutes() {
        runIfEnabled(everyFiveMinutesEnabled, "everyFiveMinutes");
    }

    @Scheduled(cron = "${scheduler.global.jobs.everyHour.cron:0 0 * * * *}", zone = "${scheduler.global.zone:Asia/Seoul}")
    public void everyHour() {
        runIfEnabled(everyHourEnabled, "everyHour");
    }

    @Scheduled(cron = "${scheduler.global.jobs.everyDayAt9am.cron:0 0 9 * * *}", zone = "${scheduler.global.zone:Asia/Seoul}")
    public void everyDayAt9am() {
        runIfEnabled(everyDayAt9amEnabled, "everyDayAt9am");
    }

    @Scheduled(cron = "${scheduler.global.jobs.weekdayAt9am.cron:0 0 9 * * MON-FRI}", zone = "${scheduler.global.zone:Asia/Seoul}")
    public void weekdayAt9am() {
        runIfEnabled(weekdayAt9amEnabled, "weekdayAt9am");
    }

    @Scheduled(cron = "${scheduler.global.jobs.everyMondayAt8am.cron:0 0 8 * * MON}", zone = "${scheduler.global.zone:Asia/Seoul}")
    public void everyMondayAt8am() {
        runIfEnabled(everyMondayAt8amEnabled, "everyMondayAt8am");
    }

    @Scheduled(cron = "${scheduler.global.jobs.firstDayOfMonth.cron:0 0 0 1 * *}", zone = "${scheduler.global.zone:Asia/Seoul}")
    public void firstDayOfMonth() {
        runIfEnabled(firstDayOfMonthEnabled, "firstDayOfMonth");
    }

    @Scheduled(cron = "${scheduler.global.jobs.firstDayOfYear.cron:0 0 0 1 1 *}", zone = "${scheduler.global.zone:Asia/Seoul}")
    public void firstDayOfYear() {
        runIfEnabled(firstDayOfYearEnabled, "firstDayOfYear");
    }

    private void runIfEnabled(boolean enabled, String triggerName) {
        if (!enabled || globalBatchJob == null) {
            return;
        }
        log.info("[Scheduler] triggerName={}", triggerName);
        globalBatchJob.run(triggerName);
    }
}
