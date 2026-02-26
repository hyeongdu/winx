package com.lge.winx.common.scheduler;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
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
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "scheduler.global.enabled", havingValue = "true", matchIfMissing = false // yml에 설정이 없으면
                                                                                                       // 기본 비활성
)
public class GlobalScheduler {

    // ──────────────────────────────────────
    // fixedDelay / fixedRate (밀리초 기반)
    // ──────────────────────────────────────

    /** 이전 작업 종료 후 5초 뒤 실행 */
    @Scheduled(fixedDelay = 5_000)
    public void everyFiveSecondsAfterDone() {
        log.info("[Scheduler] 5초 후 실행 (fixedDelay)");
        // TODO
    }

    /** 시작 기준 10초마다 실행 */
    @Scheduled(fixedRate = 10_000)
    public void everyTenSecondsFixed() {
        log.info("[Scheduler] 10초마다 실행 (fixedRate)");
        // TODO
    }

    /** 앱 시작 30초 후 첫 실행, 이후 1분마다 */
    @Scheduled(initialDelay = 30_000, fixedRate = 60_000)
    public void startAfterDelay() {
        log.info("[Scheduler] 앱 시작 30초 후 첫 실행, 이후 1분마다");
        // TODO
    }

    // ──────────────────────────────────────
    // Cron 기반 (zone = "Asia/Seoul" 권장)
    // ──────────────────────────────────────

    /** 매초 실행 */
    @Scheduled(cron = "* * * * * *", zone = "Asia/Seoul")
    public void everySecond() {
        log.info("[Scheduler] 매초 실행");
        // TODO
    }

    /** 매 1분 정각 실행 */
    @Scheduled(cron = "0 * * * * *", zone = "Asia/Seoul")
    public void everyMinute() {
        log.info("[Scheduler] 매분 실행");
        // TODO
    }

    /** 매 5분마다 실행 */
    @Scheduled(cron = "0 0/5 * * * *", zone = "Asia/Seoul")
    public void everyFiveMinutes() {
        log.info("[Scheduler] 5분마다 실행");
        // TODO
    }

    /** 매시 정각 실행 */
    @Scheduled(cron = "0 0 * * * *", zone = "Asia/Seoul")
    public void everyHour() {
        log.info("[Scheduler] 매시 정각 실행");
        // TODO
    }

    /** 매일 오전 9시 실행 */
    @Scheduled(cron = "0 0 9 * * *", zone = "Asia/Seoul")
    public void everyDayAt9am() {
        log.info("[Scheduler] 매일 오전 09:00 실행");
        // TODO
    }

    /** 평일(월~금) 오전 9시 실행 */
    @Scheduled(cron = "0 0 9 * * MON-FRI", zone = "Asia/Seoul")
    public void weekdayAt9am() {
        log.info("[Scheduler] 평일 오전 09:00 실행");
        // TODO
    }

    /** 매주 월요일 오전 8시 실행 */
    @Scheduled(cron = "0 0 8 * * MON", zone = "Asia/Seoul")
    public void everyMondayAt8am() {
        log.info("[Scheduler] 매주 월요일 오전 08:00 실행");
        // TODO
    }

    /** 매월 1일 자정 실행 */
    @Scheduled(cron = "0 0 0 1 * *", zone = "Asia/Seoul")
    public void firstDayOfMonth() {
        log.info("[Scheduler] 매월 1일 00:00 실행");
        // TODO
    }

    /** 매년 1월 1일 자정 실행 */
    @Scheduled(cron = "0 0 0 1 1 *", zone = "Asia/Seoul")
    public void firstDayOfYear() {
        log.info("[Scheduler] 매년 1월 1일 00:00 실행");
        // TODO
    }
}
