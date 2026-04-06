

package com.lge.winx.biz.measure.shared.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureAnnualForecast;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureAnnualForecastCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureAnnualForecastQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureAnnualForecastSnapshotSourceQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureAnnualForecastSnapshotSourceQueryPort.SnapshotSourceRow;
import com.lge.winx.shared.exception.CustomApiException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
class MeasureAnnualForecastSnapshotSaveServiceTest {

    @Mock
    private MeasureAnnualForecastSnapshotSourceQueryPort snapshotSourceQueryPort;

    @Mock
    private MeasureAnnualForecastQueryPort measureAnnualForecastQueryPort;

    @Mock
    private MeasureAnnualForecastCommandPort measureAnnualForecastCommandPort;

    @InjectMocks
    private MeasureAnnualForecastSnapshotSaveService service;

    private static final Long BUSINESS_ID = 1L;
    private static final Integer CAPTURE_YEAR = 2024;
    private static final Integer CAPTURE_MONTH = 3;
    private static final String CURRENT_YEAR = String.valueOf(LocalDateTime.now().getYear());

    // SecurityContextHolder에 유저 세팅 (ContextInfoUtil.getContextMemberNoToString() 대응)
    private void mockSecurityContext(String userId) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(userId, null, List.of()));
    }

    private SnapshotSourceRow sourceRow() {
        return new SnapshotSourceRow(
                BUSINESS_ID, 10L, 20L, null, 30L, 40L,
                "IL1", "KRW",
                BigDecimal.TEN, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
    }

    @Test
    @DisplayName("snapshot 원천 데이터가 있으면 저장 후 저장된 개수를 반환한다")
    void save_withSourceRows_savesAndReturnsCount() {
        // Given
        mockSecurityContext("123");
        when(snapshotSourceQueryPort.findSnapshotSourceRows(eq(BUSINESS_ID), any(Integer.class)))
                .thenReturn(List.of(sourceRow()));
        when(measureAnnualForecastQueryPort
                .findAllByBusinessIdAndCaptureYearAndCaptureMonthAndTargetYear(
                        eq(BUSINESS_ID), anyString(), anyString(), anyString()))
                .thenReturn(List.of());
        when(measureAnnualForecastCommandPort.saveAll(anyList()))
                .thenAnswer(inv -> inv.getArgument(0));

        // When
        long result = service.save(BUSINESS_ID, CAPTURE_YEAR, CAPTURE_MONTH);

        // Then
        assertThat(result).isEqualTo(1L);
        verify(measureAnnualForecastCommandPort).saveAll(anyList());
    }

    @Test
    @DisplayName("snapshot 원천 데이터가 없으면 CustomApiException을 던지고 저장하지 않는다")
    void save_noSourceRows_throwsExceptionAndNeverSaves() {
        // Given
        mockSecurityContext("123");
        when(snapshotSourceQueryPort.findSnapshotSourceRows(eq(BUSINESS_ID), any(Integer.class)))
                .thenReturn(List.of());

        // When & Then
        assertThatThrownBy(() -> service.save(BUSINESS_ID, CAPTURE_YEAR, CAPTURE_MONTH))
                .isInstanceOf(CustomApiException.class);
        verify(measureAnnualForecastCommandPort, never()).saveAll(anyList());
    }
}
