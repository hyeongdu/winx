package com.lge.winx.biz.measure.submission.domain;

import com.lge.winx.biz.freezing.persistence.entity.DeadlineSetting;
import com.lge.winx.shared.AppClock;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDate;

/**
 * DeadlineSetting으로부터 마감일(LocalDate)을 계산하는 도메인 유틸
 * <p>
 * isMonthlyRepeat=true  → 현재 연월 + 저장된 day (매월 반복)
 * isMonthlyRepeat=false → year/month/day 모두 저장값 사용 (특정 날짜)
 * setting이 null이면 현재 월의 마지막 날을 반환
 */
@Slf4j
public class DeadlineDateResolver {

    private DeadlineDateResolver() {}

    public static LocalDate resolve(DeadlineSetting setting) {
        if (setting == null || setting.getDay() == null) {

            log.info("DeadlineSetting is null");
            LocalDate today = AppClock.today();
            return today.withDayOfMonth(today.lengthOfMonth());
        }
        if (Boolean.TRUE.equals(setting.getIsMonthlyRepeat())) {
            LocalDate today = AppClock.today();
            return LocalDate.of(today.getYear(), today.getMonthValue(), setting.getDay());
        }
        return LocalDate.of(setting.getYear(), setting.getMonth(), setting.getDay());
    }
}
