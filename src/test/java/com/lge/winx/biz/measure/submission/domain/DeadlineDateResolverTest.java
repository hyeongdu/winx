package com.lge.winx.biz.measure.submission.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mockStatic;

import com.lge.winx.biz.freezing.persistence.entity.DeadlineSetting;
import com.lge.winx.shared.AppClock;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

class DeadlineDateResolverTest {

    // ── Tests ─────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("setting이 null이면 현재 월의 마지막 날을 반환한다")
    void resolve_nullSetting_returnsLastDayOfCurrentMonth() {
        // given - 2026년 3월 기준 (3월 마지막 날 = 31일)
        LocalDate fakeToday = LocalDate.of(2026, 3, 12);

        try (MockedStatic<AppClock> appClockMock = mockStatic(AppClock.class)) {
            appClockMock.when(AppClock::today).thenReturn(fakeToday);

            // when
            LocalDate result = LocalDate.from(DeadlineDateResolver.resolve(null));

            // then
            assertThat(result).isEqualTo(LocalDate.of(2026, 3, 31));
        }
    }

    @Test
    @DisplayName("setting.day가 null이면 현재 월의 마지막 날을 반환한다")
    void resolve_dayIsNull_returnsLastDayOfCurrentMonth() {
        // given - 2026년 2월 기준 (2026년 2월 마지막 날 = 28일, 평년)
        LocalDate fakeToday = LocalDate.of(2026, 2, 10);

        DeadlineSetting setting = new DeadlineSetting();
        setting.setDay(null);
        setting.setIsMonthlyRepeat(true);

        try (MockedStatic<AppClock> appClockMock = mockStatic(AppClock.class)) {
            appClockMock.when(AppClock::today).thenReturn(fakeToday);

            // when
            LocalDate result = LocalDate.from(DeadlineDateResolver.resolve(setting));

            // then
            assertThat(result).isEqualTo(LocalDate.of(2026, 2, 28));
        }
    }

    @Test
    @DisplayName("isMonthlyRepeat=true이면 현재 연월 + setting의 day를 반환한다")
    void resolve_isMonthlyRepeatTrue_returnsCurrentYearMonthWithSettingDay() {
        // given - 현재 날짜 2026년 3월 12일, setting.day = 25
        LocalDate fakeToday = LocalDate.of(2026, 3, 12);

        DeadlineSetting setting = new DeadlineSetting();
        setting.setDay(25);
        setting.setIsMonthlyRepeat(true);
        // year, month는 무시돼야 함
        setting.setYear(2025);
        setting.setMonth(1);

        try (MockedStatic<AppClock> appClockMock = mockStatic(AppClock.class)) {
            appClockMock.when(AppClock::today).thenReturn(fakeToday);

            // when
            LocalDate result = LocalDate.from(DeadlineDateResolver.resolve(setting));

            // then - year/month는 현재(2026/3), day는 setting값(25)
            assertThat(result).isEqualTo(LocalDate.of(2026, 3, 25));
        }
    }

    @Test
    @DisplayName("isMonthlyRepeat=false이면 setting의 year/month/day를 그대로 반환한다")
    void resolve_isMonthlyRepeatFalse_returnsExactSettingDate() {
        // given - AppClock은 호출되지 않아야 하므로 mock 없이 진행
        DeadlineSetting setting = new DeadlineSetting();
        setting.setYear(2026);
        setting.setMonth(5);
        setting.setDay(15);
        setting.setIsMonthlyRepeat(false);

        // when
        LocalDate result = LocalDate.from(DeadlineDateResolver.resolve(setting));

        // then
        assertThat(result).isEqualTo(LocalDate.of(2026, 5, 15));
    }
}
