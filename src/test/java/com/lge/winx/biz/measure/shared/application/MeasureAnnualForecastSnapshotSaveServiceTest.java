package com.lge.winx.biz.measure.shared.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.biz.measure.actfcsnap.application.MeasureAnnualForecastSnapshotSaveService;
import com.lge.winx.biz.measure.actfcsnap.persistence.port.MeasureAnnualForecastCommandPort;
import com.lge.winx.biz.measure.actfcsnap.persistence.port.MeasureAnnualForecastSnapshotSourceQueryPort;
import com.lge.winx.biz.measure.actfcsnap.persistence.port.MeasureAnnualForecastSnapshotSourceQueryPort.SnapshotSourceRow;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureAnnualForecast;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.fx.api.dto.ExchangeRateByYearResponse;
import com.lge.winx.fx.api.dto.ExchangeRateQueryResponse;
import com.lge.winx.fx.application.port.ExchangeRateQueryUseCase;
import java.math.BigDecimal;
import java.util.List;
import org.mockito.ArgumentCaptor;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Captor;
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
    private MeasureAnnualForecastCommandPort measureAnnualForecastCommandPort;

    @Mock
    private ExchangeRateQueryUseCase exchangeRateQueryUseCase;

    @Captor
    private ArgumentCaptor<List<MeasureAnnualForecast>> measureAnnualForecastListCaptor;

    @InjectMocks
    private MeasureAnnualForecastSnapshotSaveService service;

    private static final Long BUSINESS_ID = 1L;
    private static final Integer CAPTURE_YEAR = 2024;
    private static final Integer CAPTURE_MONTH = 3;

    // SecurityContextHolder에 유저 세팅 (ContextInfoUtil.getContextMemberNoToString() 대응)
    private void mockSecurityContext(String userId) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(userId, null, List.of()));
    }

    private SnapshotSourceRow il1Row() {
        return new SnapshotSourceRow(
                BUSINESS_ID, 10L, 20L, null, 30L, 40L,
                "READY", MeasureLevelCode.IL1.getCode(), "KRW",
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null);
    }

    private SnapshotSourceRow il2UsdRow() {
        return new SnapshotSourceRow(
                BUSINESS_ID, 10L, 20L, null, 30L, 40L,
                "ACTIVE", "02", "USD",
                BigDecimal.ONE,
                BigDecimal.ONE,
                BigDecimal.ONE,
                BigDecimal.ONE,
                BigDecimal.ONE,
                BigDecimal.ONE,
                BigDecimal.ONE,
                BigDecimal.ONE,
                BigDecimal.ONE,
                BigDecimal.ONE,
                BigDecimal.ONE,
                BigDecimal.ONE);
    }

    private static ExchangeRateByYearResponse fullYearRates(int year, BigDecimal rate) {
        return ExchangeRateByYearResponse.builder()
                .year(year)
                .jan(rate)
                .feb(rate)
                .mar(rate)
                .apr(rate)
                .may(rate)
                .jun(rate)
                .jul(rate)
                .aug(rate)
                .sep(rate)
                .oct(rate)
                .nov(rate)
                .dec(rate)
                .build();
    }

    @Test
    @DisplayName("snapshot 원천 데이터가 있으면 기존 데이터를 삭제하고 새로 저장한 개수를 반환한다")
    void save_withSourceRows_deletesAndSavesAndReturnsCount() {
        mockSecurityContext("123");
        when(snapshotSourceQueryPort.findSnapshotSourceRows(eq(BUSINESS_ID), eq(CAPTURE_YEAR)))
                .thenReturn(List.of(il1Row()));
        when(measureAnnualForecastCommandPort.saveAll(anyList()))
                .thenAnswer(inv -> inv.getArgument(0));

        // When
        long result = service.save(BUSINESS_ID, CAPTURE_YEAR, CAPTURE_MONTH);

        // Then
        assertThat(result).isEqualTo(1L);
        verify(measureAnnualForecastCommandPort)
                .deleteAllByBusinessIdAndCaptureYearAndCaptureMonthAndTargetYear(
                        eq(BUSINESS_ID), anyString(), anyString(), anyString());
        verify(measureAnnualForecastCommandPort).saveAll(anyList());
        verify(exchangeRateQueryUseCase, never()).getExchangeRates(any());
    }

    @Test
    @DisplayName("IL2+ Measure는 KRW/USD/EUR 3통화로 저장하고 동통화 제외 시 환율을 조회한다")
    void save_il2_usd_savesThreeRowsAndFetchesFxForCrossCurrency() {
        mockSecurityContext("123");
        when(snapshotSourceQueryPort.findSnapshotSourceRows(eq(BUSINESS_ID), eq(CAPTURE_YEAR)))
                .thenReturn(List.of(il2UsdRow()));
        when(exchangeRateQueryUseCase.getExchangeRates(any()))
                .thenReturn(ExchangeRateQueryResponse.builder()
                        .byYear(List.of(fullYearRates(CAPTURE_YEAR, new BigDecimal("2"))))
                        .build());
        when(measureAnnualForecastCommandPort.saveAll(anyList()))
                .thenAnswer(inv -> inv.getArgument(0));

        long result = service.save(BUSINESS_ID, CAPTURE_YEAR, CAPTURE_MONTH);

        assertThat(result).isEqualTo(3L);
        verify(exchangeRateQueryUseCase, times(2)).getExchangeRates(any());

        verify(measureAnnualForecastCommandPort).saveAll(measureAnnualForecastListCaptor.capture());
        List<MeasureAnnualForecast> saved = measureAnnualForecastListCaptor.getValue();
        assertThat(saved).hasSize(3);
        assertThat(saved.stream().map(MeasureAnnualForecast::getCurrencyCode).distinct())
                .containsExactlyInAnyOrder("KRW", "USD", "EUR");
    }

    @Test
    @DisplayName("snapshot 원천 데이터가 없으면 기존 스냅샷만 삭제하고 0을 반환하며 saveAll은 호출하지 않는다")
    void save_noSourceRows_deletesAndReturnsZeroWithoutSave() {
        mockSecurityContext("123");
        when(snapshotSourceQueryPort.findSnapshotSourceRows(eq(BUSINESS_ID), eq(CAPTURE_YEAR)))
                .thenReturn(List.of());

        long result = service.save(BUSINESS_ID, CAPTURE_YEAR, CAPTURE_MONTH);

        assertThat(result).isEqualTo(0L);
        verify(measureAnnualForecastCommandPort)
                .deleteAllByBusinessIdAndCaptureYearAndCaptureMonthAndTargetYear(
                        eq(BUSINESS_ID), anyString(), anyString(), anyString());
        verify(measureAnnualForecastCommandPort, never()).saveAll(anyList());
    }
}
