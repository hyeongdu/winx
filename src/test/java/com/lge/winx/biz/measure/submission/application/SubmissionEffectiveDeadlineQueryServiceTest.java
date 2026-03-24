package com.lge.winx.biz.measure.submission.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.lge.winx.biz.freezing.persistence.entity.DeadlineSetting;
import com.lge.winx.biz.freezing.persistence.port.DeadlineSettingQueryPort;
import com.lge.winx.biz.measure.submission.application.port.SubmissionEffectiveDeadlineResult;
import com.lge.winx.shared.AppClock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SubmissionEffectiveDeadlineQueryServiceTest {

    @Mock
    private DeadlineSettingQueryPort deadlineSettingQueryPort;

    @InjectMocks
    private SubmissionEffectiveDeadlineQueryService submissionEffectiveDeadlineQueryService;

    @Test
    @DisplayName("활성 마감일 설정이 없으면 이번 달 말 기준으로 메일 발송 가능 여부를 응답한다")
    void getEffectiveDeadline_whenDeadlineSettingMissing_returnsEndOfCurrentMonth() {
        // Given
        when(deadlineSettingQueryPort.findActiveByBusinessId(10L)).thenReturn(Optional.empty());
        LocalDate today = AppClock.today();

        // When
        SubmissionEffectiveDeadlineResult result = submissionEffectiveDeadlineQueryService.getEffectiveDeadline(10L);

        // Then
        assertThat(result.deadlineAt()).isEqualTo(today.withDayOfMonth(today.lengthOfMonth()).atTime(23, 59, 59));
        assertThat(result.mailReminderAvailable()).isTrue();
    }

    @Test
    @DisplayName("활성 마감일 설정이 있으면 계산된 마감일시와 메일 발송 가능 여부를 응답한다")
    void getEffectiveDeadline_whenDeadlineSettingExists_returnsResolvedDeadline() {
        // Given
        DeadlineSetting deadlineSetting = new DeadlineSetting();
        deadlineSetting.setNodeBusinessId(10L);
        deadlineSetting.setIsMonthlyRepeat(Boolean.FALSE);
        deadlineSetting.setYear(2024);
        deadlineSetting.setMonth(1);
        deadlineSetting.setDay(1);
        deadlineSetting.setTime(LocalTime.of(9, 0));
        when(deadlineSettingQueryPort.findActiveByBusinessId(10L)).thenReturn(Optional.of(deadlineSetting));

        // When
        SubmissionEffectiveDeadlineResult result = submissionEffectiveDeadlineQueryService.getEffectiveDeadline(10L);

        // Then
        assertThat(result.deadlineAt()).isEqualTo(LocalDate.of(2024, 1, 1).atTime(9, 0));
        assertThat(result.mailReminderAvailable()).isFalse();
    }
}
