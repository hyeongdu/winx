package com.lge.winx.biz.measure.submission.domain;

import com.lge.winx.biz.freezing.persistence.entity.DeadlineSetting;
import com.lge.winx.shared.AppClock;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * DeadlineSetting으로부터 마감일(LocalDateTime)을 계산하는 도메인 유틸
 * <p>
 * isMonthlyRepeat=true  → 현재 연월 + 저장된 day + time (매월 반복)
 * isMonthlyRepeat=false → year/month/day + time 저장값 사용 (특정 날짜)
 * setting이 null이면 현재 월의 마지막 날 23:59:59 반환
 * </p>
 */
@Slf4j
public class DeadlineDateResolver {

    private DeadlineDateResolver() {}

    public static LocalDateTime resolve(DeadlineSetting setting) {
        if (setting == null || setting.getDay() == null) {
            log.debug("DeadlineSetting is null or day is null, use last day of current month 23:59:59");
            LocalDate today = AppClock.today();
            return today.withDayOfMonth(today.lengthOfMonth()).atTime(23, 59, 59);
        }
        LocalTime time = setting.getTime() != null ? setting.getTime() : LocalTime.MIDNIGHT;
        if (Boolean.TRUE.equals(setting.getIsMonthlyRepeat())) {
            LocalDate today = AppClock.today();
            return LocalDateTime.of(LocalDate.of(today.getYear(), today.getMonthValue(), setting.getDay()), time);
        }
        return LocalDateTime.of(LocalDate.of(setting.getYear(), setting.getMonth(), setting.getDay()), time);
    }
}
