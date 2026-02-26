package com.lge.winx.common.scheduler;

import com.lge.winx.common.batch.GlobalBatchJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 공통 스케줄러 허브
 *
 * <p>
 * 전사 공통으로 사용하는 스케줄러 작업을 관리합니다.
 * 도메인 전용 스케줄링 작업은 각 도메인 패키지에 별도 클래스로 정의하세요.
 * </p>
 *
 * <pre>
 *   biz/{도메인}/scheduler/{Domain}Scheduler.java
 * </pre>
 *
 * ──────────────────────────────────────────
 * Cron 표현식: 초 분 시 일 월 요일
 * 예) "0 0 9 * * *" → 매일 오전 9시 정각
 * ──────────────────────────────────────────
 *
 * <h3>fixedDelay vs fixedRate 차이</h3>
 *
 * <pre>
 *  fixedDelay : 이전 작업 '종료 후' 지정 시간 대기 → 작업이 겹칠 걱정 없음 (권장)
 *  fixedRate  : 이전 작업 '시작 기준' 지정 시간마다 실행 → 작업 시간 > 주기면 겹칠 수 있음
 * </pre>
 *
 * <h3>스케줄러 활성화 설정 (application.yml)</h3>
 *
 * <pre>
 * scheduler:
 *   global:
 *     enabled: false  # true 로 변경하면 모든 스케줄러 및 배치 활성화
 * </pre>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GlobalScheduler {

    /** 전체 스케줄러 활성화 여부 (yml 미설정 시 기본 비활성) */
    @Value("${scheduler.global.enabled:false}")
    private boolean enabled;

    private final GlobalBatchJob globalBatchJob;

    // ──────────────────────────────────────
    // fixedDelay / fixedRate (밀리초 기반)
    // ──────────────────────────────────────

    /** 이전 작업 종료 후 5초 뒤 실행 */
    @Scheduled(fixedDelay = 5_000)
    public void everyFiveSecondsAfterDone() {
        if (!enabled)
            return;
        log.info("[Scheduler] 5초 후 실행 (fixedDelay)");
        globalBatchJob.run("everyFiveSecondsAfterDone");
    }

    /** 시작 기준 10초마다 실행 */
    @Scheduled(fixedRate = 10_000)
    public void everyTenSecondsFixed() {
        if (!enabled)
            return;
        log.info("[Scheduler] 10초마다 실행 (fixedRate)");
        globalBatchJob.run("everyTenSecondsFixed");
    }

    /** 앱 시작 30초 후 첫 실행, 이후 1분마다 */
    @Scheduled(initialDelay = 30_000, fixedRate = 60_000)
    public void startAfterDelay() {
        if (!enabled)
            return;
        log.info("[Scheduler] 앱 시작 30초 후 첫 실행, 이후 1분마다");
        globalBatchJob.run("startAfterDelay");
    }

    // ──────────────────────────────────────
    // Cron 기반 (zone = "Asia/Seoul" 권장)
    // ──────────────────────────────────────

    /** 매초 실행 */
    @Scheduled(cron = "* * * * * *", zone = "Asia/Seoul")
    public void everySecond() {
        if (!enabled)
            return;
        log.info("[Scheduler] 매초 실행");
        globalBatchJob.run("everySecond");
    }

    /** 매 1분 정각 실행 */
    @Scheduled(cron = "0 * * * * *", zone = "Asia/Seoul")
    public void everyMinute() {
        if (!enabled)
            return;
        log.info("[Scheduler] 매분 실행");
        globalBatchJob.run("everyMinute");
    }

    /** 매 5분마다 실행 */
    @Scheduled(cron = "0 0/5 * * * *", zone = "Asia/Seoul")
    public void everyFiveMinutes() {
        if (!enabled)
            return;
        log.info("[Scheduler] 5분마다 실행");
        globalBatchJob.run("everyFiveMinutes");
    }

    /** 매시 정각 실행 */
    @Scheduled(cron = "0 0 * * * *", zone = "Asia/Seoul")
    public void everyHour() {
        if (!enabled)
            return;
        log.info("[Scheduler] 매시 정각 실행");
        globalBatchJob.run("everyHour");
    }

    /** 매일 오전 9시 실행 */
    @Scheduled(cron = "0 0 9 * * *", zone = "Asia/Seoul")
    public void everyDayAt9am() {
        if (!enabled)
            return;
        log.info("[Scheduler] 매일 오전 09:00 실행");
        globalBatchJob.run("everyDayAt9am");
    }

    /** 평일(월~금) 오전 9시 실행 */
    @Scheduled(cron = "0 0 9 * * MON-FRI", zone = "Asia/Seoul")
    public void weekdayAt9am() {
        if (!enabled)
            return;
        log.info("[Scheduler] 평일 오전 09:00 실행");
        globalBatchJob.run("weekdayAt9am");
    }

    /** 매주 월요일 오전 8시 실행 */
    @Scheduled(cron = "0 0 8 * * MON", zone = "Asia/Seoul")
    public void everyMondayAt8am() {
        if (!enabled)
            return;
        log.info("[Scheduler] 매주 월요일 오전 08:00 실행");
        globalBatchJob.run("everyMondayAt8am");
    }

    /** 매월 1일 자정 실행 */
    @Scheduled(cron = "0 0 0 1 * *", zone = "Asia/Seoul")
    public void firstDayOfMonth() {
        if (!enabled)
            return;
        log.info("[Scheduler] 매월 1일 00:00 실행");
        globalBatchJob.run("firstDayOfMonth");
    }

    /** 매년 1월 1일 자정 실행 */
    @Scheduled(cron = "0 0 0 1 1 *", zone = "Asia/Seoul")
    public void firstDayOfYear() {
        if (!enabled)
            return;
        log.info("[Scheduler] 매년 1월 1일 00:00 실행");
        globalBatchJob.run("firstDayOfYear");
    }
}
