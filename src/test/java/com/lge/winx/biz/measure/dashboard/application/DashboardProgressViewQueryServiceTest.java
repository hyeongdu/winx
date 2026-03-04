package com.lge.winx.biz.measure.dashboard.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.lge.winx.biz.measure.dashboard.api.dto.ProgressViewResponse;
import com.lge.winx.biz.measure.dashboard.persistence.port.DashboardProgressViewQueryPort;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.fx.domain.enums.CurrencyCode;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.exception.CustomApiException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DashboardProgressViewQueryServiceTest {

    @Mock
    private DashboardProgressViewQueryPort dashboardProgressViewQueryPort;

    @Mock
    private DashboardCurrencyConverter dashboardCurrencyConverter;

    @Mock
    private DashboardCurrencyConverter.RequestContext requestContext;

    @InjectMocks
    private DashboardProgressViewQueryService dashboardProgressViewQueryService;

    @org.junit.jupiter.api.BeforeEach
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
    void getProgressView_throwsWhenBusinessIdIsNull() {
        assertThrows(CustomApiException.class,
                () -> dashboardProgressViewQueryService.getProgressView(null, null, CurrencyCode.KRW, null, null, null, null));
    }

    @Test
    void getProgressView_throwsWhenYearIsNotCurrentYear() {
        int nonCurrentYear = AppClock.nowDateTime().getYear() - 1;

        assertThrows(CustomApiException.class,
                () -> dashboardProgressViewQueryService.getProgressView(10L, nonCurrentYear, CurrencyCode.KRW, null, null, null, null));
        verifyNoInteractions(dashboardProgressViewQueryPort);
    }

    @Test
    void getProgressView_buildsResponse_withEffectiveFilterAndZeroItems() {
        LocalDateTime now = AppClock.nowDateTime();
        int currentYear = now.getYear();
        int currentMonth = now.getMonthValue();

        when(dashboardProgressViewQueryPort.findSnapshotTotals(
                eq(10L),
                eq(currentYear),
                argThat(f -> f.getType() == DashboardProgressViewQueryPort.FilterType.NONE && f.getId() == null)))
                .thenReturn(new DashboardProgressViewQueryPort.SnapshotTotals(10L, new BigDecimal("1000")));
        when(dashboardProgressViewQueryPort.findSnapshotTotals(
                eq(10L),
                eq(currentYear),
                argThat(f -> f.getType() == DashboardProgressViewQueryPort.FilterType.INITIATIVE
                        && Long.valueOf(401L).equals(f.getId()))))
                .thenReturn(new DashboardProgressViewQueryPort.SnapshotTotals(4L, new BigDecimal("400")));
        when(dashboardProgressViewQueryPort.findSnapshotMonthlyPotentialByCurrency(
                eq(10L),
                eq(currentYear),
                argThat(f -> f.getType() == DashboardProgressViewQueryPort.FilterType.NONE && f.getId() == null)))
                .thenReturn(List.of(new DashboardProgressViewQueryPort.CurrencyMonthlyAmountRow(
                        "KRW",
                        new BigDecimal("100"), new BigDecimal("100"), new BigDecimal("100"), new BigDecimal("100"),
                        new BigDecimal("100"), new BigDecimal("100"), new BigDecimal("100"), new BigDecimal("100"),
                        new BigDecimal("100"), new BigDecimal("100"), new BigDecimal("100"), new BigDecimal("100"))));
        when(dashboardProgressViewQueryPort.findSnapshotMonthlyPotentialByCurrency(
                eq(10L),
                eq(currentYear),
                argThat(f -> f.getType() == DashboardProgressViewQueryPort.FilterType.INITIATIVE
                        && Long.valueOf(401L).equals(f.getId()))))
                .thenReturn(List.of(new DashboardProgressViewQueryPort.CurrencyMonthlyAmountRow(
                        "KRW",
                        new BigDecimal("40"), new BigDecimal("40"), new BigDecimal("40"), new BigDecimal("40"),
                        new BigDecimal("40"), new BigDecimal("40"), new BigDecimal("40"), new BigDecimal("40"),
                        new BigDecimal("40"), new BigDecimal("40"), new BigDecimal("40"), new BigDecimal("40"))));

        Map<Long, String> activeModules = new LinkedHashMap<>();
        activeModules.put(101L, "A Module");
        activeModules.put(202L, "B Module");
        when(dashboardProgressViewQueryPort.findActiveModuleNames(10L)).thenReturn(activeModules);

        when(dashboardProgressViewQueryPort.findModuleAggregates(
                eq(10L),
                eq(currentYear),
                argThat(f -> f.getType() == DashboardProgressViewQueryPort.FilterType.INITIATIVE
                        && Long.valueOf(401L).equals(f.getId())))).thenReturn(List.of(
                new DashboardProgressViewQueryPort.ModuleAggregateRow(101L, "A Module", 4L, new BigDecimal("400"))));
        when(dashboardProgressViewQueryPort.findLevelAggregates(
                eq(10L),
                eq(currentYear),
                argThat(f -> f.getType() == DashboardProgressViewQueryPort.FilterType.INITIATIVE
                        && Long.valueOf(401L).equals(f.getId())))).thenReturn(List.of(
                new DashboardProgressViewQueryPort.LevelAggregateRow(MeasureLevelCode.IL1.getCode(), 3L, new BigDecimal("300")),
                new DashboardProgressViewQueryPort.LevelAggregateRow(MeasureLevelCode.IL2.getCode(), 1L, new BigDecimal("100"))));

        when(dashboardProgressViewQueryPort.findModuleMonthlyPotential(
                eq(10L),
                eq(currentYear),
                argThat(f -> f.getType() == DashboardProgressViewQueryPort.FilterType.INITIATIVE
                        && Long.valueOf(401L).equals(f.getId())))).thenReturn(List.of(
                new DashboardProgressViewQueryPort.ModuleMonthlyRow(
                        101L, "A Module", "KRW",
                        new BigDecimal("10"), new BigDecimal("20"), new BigDecimal("30"), new BigDecimal("40"),
                        new BigDecimal("50"), new BigDecimal("60"), new BigDecimal("70"), new BigDecimal("80"),
                        new BigDecimal("90"), new BigDecimal("100"), new BigDecimal("110"), new BigDecimal("120"))));
        when(dashboardProgressViewQueryPort.findLevelMonthlyPotential(
                eq(10L),
                eq(currentYear),
                argThat(f -> f.getType() == DashboardProgressViewQueryPort.FilterType.INITIATIVE
                        && Long.valueOf(401L).equals(f.getId())))).thenReturn(List.of(
                new DashboardProgressViewQueryPort.LevelMonthlyRow(
                        MeasureLevelCode.IL1.getCode(), "KRW",
                        new BigDecimal("1"), new BigDecimal("2"), new BigDecimal("3"), new BigDecimal("4"),
                        new BigDecimal("5"), new BigDecimal("6"), new BigDecimal("7"), new BigDecimal("8"),
                        new BigDecimal("9"), new BigDecimal("10"), new BigDecimal("11"), new BigDecimal("12"))));

        ProgressViewResponse response = dashboardProgressViewQueryService.getProgressView(
                10L, currentYear, CurrencyCode.KRW, 101L, 201L, 301L, 401L);

        assertThat(response.getScope().getEffectiveFilter().getType()).isEqualTo("initiative");
        assertThat(response.getScope().getEffectiveFilter().getId()).isEqualTo(401L);
        assertThat(response.getScope().getFilterInputs().getModuleId()).isEqualTo(101L);
        assertThat(response.getScope().getFilterInputs().getWorkstreamId()).isEqualTo(201L);
        assertThat(response.getScope().getFilterInputs().getProjectId()).isEqualTo(301L);
        assertThat(response.getScope().getFilterInputs().getInitiativeId()).isEqualTo(401L);

        assertThat(response.getTotals().getBusinessTotalMeasureCount()).isEqualTo(10L);
        assertThat(response.getTotals().getBusinessTotalPotential()).isEqualByComparingTo("1200");
        assertThat(response.getTotals().getFilteredTotalMeasureCount()).isEqualTo(4L);
        assertThat(response.getTotals().getFilteredTotalPotential()).isEqualByComparingTo("480");

        assertThat(response.getDonutByModule().getItems()).hasSize(2);
        ProgressViewResponse.ModuleItem aModule = response.getDonutByModule().getItems().stream()
                .filter(i -> Long.valueOf(101L).equals(i.getModuleId()))
                .findFirst().orElseThrow();
        ProgressViewResponse.ModuleItem bModule = response.getDonutByModule().getItems().stream()
                .filter(i -> Long.valueOf(202L).equals(i.getModuleId()))
                .findFirst().orElseThrow();
        assertThat(aModule.getMeasureCount()).isEqualTo(4L);
        assertThat(aModule.getPotentialTotal()).isEqualByComparingTo("780");
        assertThat(aModule.getCountRatio()).isEqualByComparingTo("0.400000");
        assertThat(aModule.getAmountRatio()).isEqualByComparingTo("0.650000");
        assertThat(bModule.getMeasureCount()).isZero();
        assertThat(bModule.getPotentialTotal()).isEqualByComparingTo("0");

        assertThat(response.getDonutByLevel().getItems()).hasSize(4);
        ProgressViewResponse.LevelItem il3 = response.getDonutByLevel().getItems().stream()
                .filter(i -> MeasureLevelCode.IL3.getCode().equals(i.getLevelCode()))
                .findFirst().orElseThrow();
        assertThat(il3.getMeasureCount()).isZero();
        assertThat(il3.getPotentialTotal()).isEqualByComparingTo("0");

        assertThat(response.getStackedMonthlyByModule().getMonths()).containsExactly(1,2,3,4,5,6,7,8,9,10,11,12);
        assertThat(response.getStackedMonthlyByModule().getCurrentMonth()).isEqualTo(currentMonth);
        assertThat(response.getStackedMonthlyByModule().getSeries()).hasSize(2);
        assertThat(response.getStackedMonthlyByLevel().getSeries()).hasSize(4);

        verify(dashboardProgressViewQueryPort).findSnapshotTotals(
                eq(10L), eq(currentYear),
                argThat(f -> f.getType() == DashboardProgressViewQueryPort.FilterType.NONE && f.getId() == null));
        verify(dashboardProgressViewQueryPort).findSnapshotTotals(
                eq(10L), eq(currentYear),
                argThat(f -> f.getType() == DashboardProgressViewQueryPort.FilterType.INITIATIVE && Long.valueOf(401L).equals(f.getId())));
        verify(dashboardProgressViewQueryPort).findModuleAggregates(
                eq(10L), eq(currentYear),
                argThat(f -> f.getType() == DashboardProgressViewQueryPort.FilterType.INITIATIVE && Long.valueOf(401L).equals(f.getId())));
    }

    @Test
    void getProgressView_reusesBusinessTotalsWhenEffectiveFilterIsNone() {
        int currentYear = AppClock.nowDateTime().getYear();

        when(dashboardProgressViewQueryPort.findSnapshotTotals(
                eq(10L),
                eq(currentYear),
                argThat(f -> f.getType() == DashboardProgressViewQueryPort.FilterType.NONE && f.getId() == null)))
                .thenReturn(new DashboardProgressViewQueryPort.SnapshotTotals(10L, new BigDecimal("1000")));
        when(dashboardProgressViewQueryPort.findSnapshotMonthlyPotentialByCurrency(
                eq(10L),
                eq(currentYear),
                argThat(f -> f.getType() == DashboardProgressViewQueryPort.FilterType.NONE && f.getId() == null)))
                .thenReturn(List.of(new DashboardProgressViewQueryPort.CurrencyMonthlyAmountRow(
                        "KRW",
                        new BigDecimal("100"), new BigDecimal("100"), new BigDecimal("100"), new BigDecimal("100"),
                        new BigDecimal("100"), new BigDecimal("100"), new BigDecimal("100"), new BigDecimal("100"),
                        new BigDecimal("100"), new BigDecimal("100"), new BigDecimal("100"), new BigDecimal("100"))));

        when(dashboardProgressViewQueryPort.findActiveModuleNames(10L)).thenReturn(Map.of());
        when(dashboardProgressViewQueryPort.findModuleAggregates(
                eq(10L),
                eq(currentYear),
                argThat(f -> f.getType() == DashboardProgressViewQueryPort.FilterType.NONE && f.getId() == null)))
                .thenReturn(List.of());
        when(dashboardProgressViewQueryPort.findLevelAggregates(
                eq(10L),
                eq(currentYear),
                argThat(f -> f.getType() == DashboardProgressViewQueryPort.FilterType.NONE && f.getId() == null)))
                .thenReturn(List.of());
        when(dashboardProgressViewQueryPort.findModuleMonthlyPotential(
                eq(10L),
                eq(currentYear),
                argThat(f -> f.getType() == DashboardProgressViewQueryPort.FilterType.NONE && f.getId() == null)))
                .thenReturn(List.of());
        when(dashboardProgressViewQueryPort.findLevelMonthlyPotential(
                eq(10L),
                eq(currentYear),
                argThat(f -> f.getType() == DashboardProgressViewQueryPort.FilterType.NONE && f.getId() == null)))
                .thenReturn(List.of());

        ProgressViewResponse response = dashboardProgressViewQueryService.getProgressView(
                10L, currentYear, CurrencyCode.KRW, null, null, null, null);

        assertThat(response.getTotals().getBusinessTotalMeasureCount()).isEqualTo(10L);
        assertThat(response.getTotals().getFilteredTotalMeasureCount()).isEqualTo(10L);
        assertThat(response.getTotals().getBusinessTotalPotential()).isEqualByComparingTo("1200");
        assertThat(response.getTotals().getFilteredTotalPotential()).isEqualByComparingTo("1200");

        verify(dashboardProgressViewQueryPort, times(1)).findSnapshotTotals(
                eq(10L),
                eq(currentYear),
                argThat(f -> f.getType() == DashboardProgressViewQueryPort.FilterType.NONE && f.getId() == null));
        verify(dashboardProgressViewQueryPort, times(1)).findSnapshotMonthlyPotentialByCurrency(
                eq(10L),
                eq(currentYear),
                argThat(f -> f.getType() == DashboardProgressViewQueryPort.FilterType.NONE && f.getId() == null));
    }
}

