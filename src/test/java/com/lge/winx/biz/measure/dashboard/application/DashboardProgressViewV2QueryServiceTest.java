package com.lge.winx.biz.measure.dashboard.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import com.lge.winx.biz.measure.dashboard.api.dto.ProgressViewV2Response;
import com.lge.winx.biz.measure.dashboard.persistence.port.DashboardProgressViewV2QueryPort;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.fx.domain.enums.CurrencyCode;
import com.lge.winx.shared.AppClock;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DashboardProgressViewV2QueryServiceTest {

    @Mock
    private DashboardProgressViewV2QueryPort port;

    @Mock
    private DashboardCurrencyConverter dashboardCurrencyConverter;

    @Mock
    private DashboardCurrencyConverter.RequestContext requestContext;

    @InjectMocks
    private DashboardProgressViewV2QueryService service;

    @BeforeEach
    void setUp() {
        lenient().when(dashboardCurrencyConverter.newContext(anyLong(), anyInt(), any())).thenReturn(requestContext);
        lenient().when(requestContext.convertMonthly(any(), anyList())).thenAnswer(invocation -> invocation.getArgument(1));
        lenient().when(requestContext.sumConvertedMonthly(any(), anyList())).thenAnswer(invocation -> {
            @SuppressWarnings("unchecked")
            List<BigDecimal> monthly = invocation.getArgument(1, List.class);
            return monthly.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        });
    }

    @Test
    @DisplayName("4월에 1월 2월 snapshot 이 있으면 3월은 live annual total 을 내려준다")
    void getProgressView_whenPreviousMonthSnapshotMissing_usesPreviousMonthAsLiveMonth() {
        LocalDateTime now = LocalDateTime.of(2026, 4, 15, 10, 0);
        stubNoFilterBase(now.getYear());
        when(port.findDimensionSnapshotAnnualRows(eq(10L), eq(now.getYear()), any(), any(), eq(CurrencyCode.KRW)))
                .thenReturn(List.of(
                        dimensionSnapshotRow("01", 101L, "Module A", "module", "KRW", "1"),
                        dimensionSnapshotRow("02", 101L, "Module A", "module", "KRW", "2")));
        when(port.findLevelSnapshotAnnualRows(eq(10L), eq(now.getYear()), any(), eq(CurrencyCode.KRW)))
                .thenReturn(List.of(
                        levelSnapshotRow("01", MeasureLevelCode.IL1.getCode(), "KRW", "3"),
                        levelSnapshotRow("02", MeasureLevelCode.IL1.getCode(), "KRW", "4")));
        when(port.findSnapshotCaptureMonths(eq(10L), eq(now.getYear()), any(), eq(CurrencyCode.KRW)))
                .thenReturn(List.of("01", "02"));

        try (MockedStatic<AppClock> appClock = mockClock(now)) {
            ProgressViewV2Response response = service.getProgressView(
                    10L, now.getYear(), CurrencyCode.KRW, null, null, null, null);

            assertThat(response.getStackedMonthlyByDimension().getSeries()).hasSize(1);
            assertThat(response.getStackedMonthlyByDimension().getSeries().get(0).getValues())
                    .containsExactly(
                            new BigDecimal("12"),
                            new BigDecimal("24"),
                            new BigDecimal("120"),
                            BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                            BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                            BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);

            ProgressViewV2Response.LevelSeries il1 = response.getStackedMonthlyByLevel().getSeries().stream()
                    .filter(item -> MeasureLevelCode.IL1.getCode().equals(item.getLevelCode()))
                    .findFirst()
                    .orElseThrow();
            assertThat(il1.getValues())
                    .containsExactly(
                            new BigDecimal("36"),
                            new BigDecimal("48"),
                            new BigDecimal("60"),
                            BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                            BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                            BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);

            assertThat(response.getDonutByDimension().getItems().get(0).getCountRatio())
                    .isEqualByComparingTo("1.000000");
            assertThat(response.getDonutByDimension().getItems().get(0).getAmountRatio())
                    .isEqualByComparingTo("1.000000");
        }
    }

    @Test
    @DisplayName("4월에 2월 3월 snapshot 이 있으면 4월은 live annual total 을 내려준다")
    void getProgressView_whenPreviousMonthSnapshotExists_usesCurrentMonthAsLiveMonth() {
        LocalDateTime now = LocalDateTime.of(2026, 4, 15, 10, 0);
        stubNoFilterBase(now.getYear());
        when(port.findDimensionSnapshotAnnualRows(eq(10L), eq(now.getYear()), any(), any(), eq(CurrencyCode.KRW)))
                .thenReturn(List.of(
                        dimensionSnapshotRow("02", 101L, "Module A", "module", "KRW", "2"),
                        dimensionSnapshotRow("03", 101L, "Module A", "module", "KRW", "3")));
        when(port.findLevelSnapshotAnnualRows(eq(10L), eq(now.getYear()), any(), eq(CurrencyCode.KRW)))
                .thenReturn(List.of(
                        levelSnapshotRow("02", MeasureLevelCode.IL1.getCode(), "KRW", "4"),
                        levelSnapshotRow("03", MeasureLevelCode.IL1.getCode(), "KRW", "5")));
        when(port.findSnapshotCaptureMonths(eq(10L), eq(now.getYear()), any(), eq(CurrencyCode.KRW)))
                .thenReturn(List.of("02", "03"));

        try (MockedStatic<AppClock> appClock = mockClock(now)) {
            ProgressViewV2Response response = service.getProgressView(
                    10L, now.getYear(), CurrencyCode.KRW, null, null, null, null);

            assertThat(response.getStackedMonthlyByDimension().getSeries().get(0).getValues())
                    .containsExactly(
                            BigDecimal.ZERO,
                            new BigDecimal("24"),
                            new BigDecimal("36"),
                            new BigDecimal("120"),
                            BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                            BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);

            ProgressViewV2Response.LevelSeries il1 = response.getStackedMonthlyByLevel().getSeries().stream()
                    .filter(item -> MeasureLevelCode.IL1.getCode().equals(item.getLevelCode()))
                    .findFirst()
                    .orElseThrow();
            assertThat(il1.getValues())
                    .containsExactly(
                            BigDecimal.ZERO,
                            new BigDecimal("48"),
                            new BigDecimal("60"),
                            new BigDecimal("60"),
                            BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                            BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        }
    }

    @Test
    @DisplayName("1월에는 snapshot 이 없으면 1월 live annual total 을 내려준다")
    void getProgressView_whenJanuaryAndNoSnapshot_usesJanuaryAsLiveMonth() {
        LocalDateTime now = LocalDateTime.of(2026, 1, 15, 10, 0);
        stubNoFilterBase(now.getYear());
        when(port.findDimensionSnapshotAnnualRows(eq(10L), eq(now.getYear()), any(), any(), eq(CurrencyCode.KRW)))
                .thenReturn(List.of());
        when(port.findLevelSnapshotAnnualRows(eq(10L), eq(now.getYear()), any(), eq(CurrencyCode.KRW)))
                .thenReturn(List.of());
        when(port.findSnapshotCaptureMonths(eq(10L), eq(now.getYear()), any(), eq(CurrencyCode.KRW)))
                .thenReturn(List.of());

        try (MockedStatic<AppClock> appClock = mockClock(now)) {
            ProgressViewV2Response response = service.getProgressView(
                    10L, now.getYear(), CurrencyCode.KRW, null, null, null, null);

            assertThat(response.getStackedMonthlyByDimension().getSeries().get(0).getValues())
                    .containsExactly(
                            new BigDecimal("120"),
                            BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                            BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                            BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        }
    }

    private void stubNoFilterBase(int year) {
        when(port.findSnapshotTotals(eq(10L), eq(year), any()))
                .thenReturn(1L);
        when(port.findSnapshotMonthlyPotentialByCurrency(eq(10L), eq(year), any()))
                .thenReturn(List.of(currencyMonthlyRow("KRW", "10")));
        when(port.findDimensionAggregates(eq(10L), eq(year), any(), any()))
                .thenReturn(List.of(
                        new DashboardProgressViewV2QueryPort.DimensionAggregateRow(101L, "Module A", "module", 1L, new BigDecimal("120"))));
        when(port.findDimensionMonthlyPotential(eq(10L), eq(year), any(), any()))
                .thenReturn(List.of(dimensionMonthlyRow(101L, "Module A", "module", "KRW", "10")));
        when(port.findLevelAggregates(eq(10L), eq(year), any()))
                .thenReturn(List.of(
                        new DashboardProgressViewV2QueryPort.LevelAggregateRow(MeasureLevelCode.IL1.getCode(), 1L, new BigDecimal("60"))));
        when(port.findLevelMonthlyPotential(eq(10L), eq(year), any()))
                .thenReturn(List.of(levelMonthlyRow(MeasureLevelCode.IL1.getCode(), "KRW", "5")));
    }

    private MockedStatic<AppClock> mockClock(LocalDateTime now) {
        MockedStatic<AppClock> appClock = mockStatic(AppClock.class);
        appClock.when(AppClock::nowDateTime).thenReturn(now);
        appClock.when(AppClock::getDefaultZoneId).thenReturn(ZoneId.of("Asia/Seoul"));
        return appClock;
    }

    private DashboardProgressViewV2QueryPort.CurrencyMonthlyAmountRow currencyMonthlyRow(String currencyCode, String amount) {
        BigDecimal value = new BigDecimal(amount);
        return new DashboardProgressViewV2QueryPort.CurrencyMonthlyAmountRow(
                currencyCode, value, value, value, value, value, value, value, value, value, value, value, value);
    }

    private DashboardProgressViewV2QueryPort.DimensionMonthlyRow dimensionMonthlyRow(
            Long id, String name, String type, String currencyCode, String amount) {
        BigDecimal value = new BigDecimal(amount);
        return new DashboardProgressViewV2QueryPort.DimensionMonthlyRow(
                id, name, type, currencyCode,
                value, value, value, value, value, value, value, value, value, value, value, value);
    }

    private DashboardProgressViewV2QueryPort.LevelMonthlyRow levelMonthlyRow(
            String levelCode, String currencyCode, String amount) {
        BigDecimal value = new BigDecimal(amount);
        return new DashboardProgressViewV2QueryPort.LevelMonthlyRow(
                levelCode, currencyCode,
                value, value, value, value, value, value, value, value, value, value, value, value);
    }

    private DashboardProgressViewV2QueryPort.DimensionSnapshotRow dimensionSnapshotRow(
            String captureMonth, Long id, String name, String type, String currencyCode, String amount) {
        BigDecimal value = new BigDecimal(amount);
        return new DashboardProgressViewV2QueryPort.DimensionSnapshotRow(
                captureMonth, id, name, type, currencyCode,
                value, value, value, value, value, value, value, value, value, value, value, value);
    }

    private DashboardProgressViewV2QueryPort.LevelSnapshotRow levelSnapshotRow(
            String captureMonth, String levelCode, String currencyCode, String amount) {
        BigDecimal value = new BigDecimal(amount);
        return new DashboardProgressViewV2QueryPort.LevelSnapshotRow(
                captureMonth, levelCode, currencyCode,
                value, value, value, value, value, value, value, value, value, value, value, value);
    }
}
