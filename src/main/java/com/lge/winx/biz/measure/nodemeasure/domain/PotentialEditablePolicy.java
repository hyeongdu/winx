package com.lge.winx.biz.measure.nodemeasure.domain;

import com.lge.winx.biz.freezing.persistence.entity.FreezingPotential;
import com.lge.winx.shared.AppClock;
import java.time.LocalDate;

/**
 * MeasurePotentialDetail의 월별 수정 가능 여부를 판단하는 도메인 정책
 *
 * FreezingPotential 없을 때 (기본 룰):
 *   - 현재 연월과 일치하는 셀만 true, 나머지 false
 *
 * FreezingPotential 있을 때:
 *   - detail.year/month <= freezing.year/month → false (동결)
 *   - detail.year/month > freezing.year/month  → true
 */
public class PotentialEditablePolicy {

    private PotentialEditablePolicy() {}

    public static boolean isEditable(int detailYear, int month, FreezingPotential freezing) {
        if (freezing == null) {
            return isCurrentYearMonth(detailYear, month);
        }
        return isBeyondFreezing(detailYear, month, freezing.getYear(), freezing.getMonth());
    }

    private static boolean isCurrentYearMonth(int detailYear, int month) {
        LocalDate today = AppClock.today();
        return detailYear == today.getYear() && month == today.getMonthValue();
    }

    private static boolean isBeyondFreezing(int detailYear, int month, int freezingYear, int freezingMonth) {
        if (detailYear != freezingYear) {
            return detailYear > freezingYear;
        }
        return month > freezingMonth;
    }
}
