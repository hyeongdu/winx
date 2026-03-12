package com.lge.winx.biz.measure.submission.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mockStatic;

import com.lge.winx.biz.freezing.persistence.entity.DeadlineSetting;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.AppClock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

class MeasureSubmitPolicyTest {

    // ── Fixture helpers ───────────────────────────────────────────────────────

    private NodeMeasure measureOf(ComMeasureStatusCode status, MeasureLevelCode level) {
        NodeMeasure m = new NodeMeasure();
        m.setId(1L);
        m.setTrackingId("M-0001");
        m.setName("Test Measure");
        m.setMeasureStatusCode(status.getCode());
        m.setMeasureLevelCode(level.getCode());
        return m;
    }

    /**
     * isMonthlyRepeat=false로 고정된 특정 날짜 기반 setting 생성
     * AppClock.today() 호출 없이 year/month/day를 직접 사용
     */
    private DeadlineSetting settingOf(int year, int month, int day, LocalTime time) {
        DeadlineSetting s = new DeadlineSetting();
        s.setYear(year);
        s.setMonth(month);
        s.setDay(day);
        s.setTime(time);
        s.setIsMonthlyRepeat(false);
        return s;
    }

    // ── Tests ─────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("setting이 null이면 false를 반환한다")
    void canSubmit_nullSetting_returnsFalse() {
        // given
        NodeMeasure measure = measureOf(ComMeasureStatusCode.START, MeasureLevelCode.IL2);

        // when
        boolean result = MeasureSubmitPolicy.canSubmit(measure, null);

        // then
        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("setting.time이 null이면 false를 반환한다")
    void canSubmit_nullTime_returnsFalse() {
        // given
        NodeMeasure measure = measureOf(ComMeasureStatusCode.START, MeasureLevelCode.IL2);

        DeadlineSetting setting = new DeadlineSetting();
        setting.setDay(25);
        setting.setTime(null);
        setting.setIsMonthlyRepeat(false);

        // when
        boolean result = MeasureSubmitPolicy.canSubmit(measure, setting);

        // then
        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("MeasureStatus가 START가 아니면(COMPLETED) false를 반환한다")
    void canSubmit_statusNotStart_returnsFalse() {
        // given
        NodeMeasure measure = measureOf(ComMeasureStatusCode.COMPLETED, MeasureLevelCode.IL2);
        DeadlineSetting setting = settingOf(2026, 3, 31, LocalTime.of(18, 0));

        // when
        boolean result = MeasureSubmitPolicy.canSubmit(measure, setting);

        // then
        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("MeasureLevel이 IL2 미만이면(IL1) false를 반환한다")
    void canSubmit_levelBelowIl2_returnsFalse() {
        // given
        NodeMeasure measure = measureOf(ComMeasureStatusCode.START, MeasureLevelCode.IL1);
        DeadlineSetting setting = settingOf(2026, 3, 31, LocalTime.of(18, 0));

        // when
        boolean result = MeasureSubmitPolicy.canSubmit(measure, setting);

        // then
        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("현재 시각이 마감 일시 이후이면 false를 반환한다")
    void canSubmit_afterDeadline_returnsFalse() {
        // given
        NodeMeasure measure = measureOf(ComMeasureStatusCode.START, MeasureLevelCode.IL2);
        // 마감: 2026-03-25 18:00
        DeadlineSetting setting = settingOf(2026, 3, 25, LocalTime.of(18, 0));
        // 현재: 2026-03-25 19:00 (마감 이후)
        LocalDateTime fakeNow = LocalDateTime.of(2026, 3, 25, 19, 0);

        try (MockedStatic<AppClock> appClockMock = mockStatic(AppClock.class)) {
            appClockMock.when(AppClock::nowDateTime).thenReturn(fakeNow);

            // when
            boolean result = MeasureSubmitPolicy.canSubmit(measure, setting);

            // then
            assertThat(result).isFalse();
        }
    }

    @Test
    @DisplayName("모든 조건 충족 시(IL2, START, 마감 전) true를 반환한다")
    void canSubmit_allConditionsMet_il2_returnsTrue() {
        // given
        NodeMeasure measure = measureOf(ComMeasureStatusCode.START, MeasureLevelCode.IL2);
        // 마감: 2026-03-25 18:00
        DeadlineSetting setting = settingOf(2026, 3, 25, LocalTime.of(18, 0));
        // 현재: 2026-03-25 17:59 (마감 1분 전)
        LocalDateTime fakeNow = LocalDateTime.of(2026, 3, 25, 17, 59);

        try (MockedStatic<AppClock> appClockMock = mockStatic(AppClock.class)) {
            appClockMock.when(AppClock::nowDateTime).thenReturn(fakeNow);

            // when
            boolean result = MeasureSubmitPolicy.canSubmit(measure, setting);

            // then
            assertThat(result).isTrue();
        }
    }

    @Test
    @DisplayName("IL3도 IL2 이상이므로 마감 전이면 true를 반환한다")
    void canSubmit_il3Level_returnsTrue() {
        // given
        NodeMeasure measure = measureOf(ComMeasureStatusCode.START, MeasureLevelCode.IL3);
        // 마감: 2026-03-25 18:00
        DeadlineSetting setting = settingOf(2026, 3, 25, LocalTime.of(18, 0));
        // 현재: 2026-03-20 10:00 (마감 전)
        LocalDateTime fakeNow = LocalDateTime.of(2026, 3, 20, 10, 0);

        try (MockedStatic<AppClock> appClockMock = mockStatic(AppClock.class)) {
            appClockMock.when(AppClock::nowDateTime).thenReturn(fakeNow);

            // when
            boolean result = MeasureSubmitPolicy.canSubmit(measure, setting);

            // then
            assertThat(result).isTrue();
        }
    }
}
