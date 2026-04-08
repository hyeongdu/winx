package com.lge.winx.biz.measure.shared.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.lge.winx.biz.measure.actfcsnap.application.MeasureAnnualForecastSnapshotExistsService;
import com.lge.winx.biz.measure.actfcsnap.persistence.port.MeasureAnnualForecastQueryPort;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MeasureAnnualForecastSnapshotExistsServiceTest {

    @Mock
    private MeasureAnnualForecastQueryPort measureAnnualForecastQueryPort;

    @InjectMocks
    private MeasureAnnualForecastSnapshotExistsService service;

    private static final Long BUSINESS_ID = 1L;
    private static final Integer CAPTURE_YEAR = 2024;
    private static final Integer CAPTURE_MONTH = 3;

    @Test
    @DisplayName("snapshot이 존재하면 true를 반환한다")
    void exists_snapshotExists_returnsTrue() {
        // Given
        when(measureAnnualForecastQueryPort
                .existsByBusinessIdAndCaptureYearAndCaptureMonthAndTargetYear(
                        eq(BUSINESS_ID), anyString(), anyString(), anyString()))
                .thenReturn(true);

        // When
        boolean result = service.exists(BUSINESS_ID, CAPTURE_YEAR, CAPTURE_MONTH);

        // Then
        assertThat(result).isTrue();
    }

    @Test
    @DisplayName("snapshot이 존재하지 않으면 false를 반환한다")
    void exists_snapshotNotExists_returnsFalse() {
        // Given
        when(measureAnnualForecastQueryPort
                .existsByBusinessIdAndCaptureYearAndCaptureMonthAndTargetYear(
                        eq(BUSINESS_ID), anyString(), anyString(), anyString()))
                .thenReturn(false);

        // When
        boolean result = service.exists(BUSINESS_ID, CAPTURE_YEAR, CAPTURE_MONTH);

        // Then
        assertThat(result).isFalse();
    }
}