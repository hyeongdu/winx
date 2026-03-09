package com.lge.winx.biz.measure.dashboard.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.lge.winx.biz.measure.dashboard.api.dto.TargetViewResponse;
import com.lge.winx.biz.measure.dashboard.persistence.port.DashboardTargetViewQueryPort;
import com.lge.winx.fx.domain.enums.CurrencyCode;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.exception.CustomApiException;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DashboardTargetViewQueryServiceTest {

    @Mock
    private DashboardTargetViewQueryPort dashboardTargetViewQueryPort;

    @Mock
    private DashboardCurrencyConverter dashboardCurrencyConverter;

    @Mock
    private DashboardCurrencyConverter.RequestContext requestContext;

    @InjectMocks
    private DashboardTargetViewQueryService dashboardTargetViewQueryService;

    @org.junit.jupiter.api.BeforeEach
    void setUp() {
        lenient().when(dashboardCurrencyConverter.newContext(anyLong(), anyInt(), any())).thenReturn(requestContext);
        lenient().when(requestContext.convertMonthly(any(), anyList())).thenAnswer(invocation -> invocation.getArgument(1));
    }

    @Test
    void getTargetView_throwsWhenBusinessIdIsNull() {
        assertThrows(CustomApiException.class,
                () -> dashboardTargetViewQueryService.getTargetView(null, null, CurrencyCode.KRW, "MONTH"));
    }

    @Test
    void getTargetView_throwsWhenYearIsNotCurrentYear() {
        int nonCurrentYear = AppClock.nowDateTime().getYear() - 1;

        assertThrows(CustomApiException.class,
                () -> dashboardTargetViewQueryService.getTargetView(10L, nonCurrentYear, CurrencyCode.KRW, "MONTH"));
        verifyNoInteractions(dashboardTargetViewQueryPort);
    }

    @Test
    void getTargetView_buildsMonthResponse_andFillsMissingActiveModuleWithZero() {
        int currentYear = AppClock.nowDateTime().getYear();

        Map<Long, String> activeModules = new LinkedHashMap<>();
        activeModules.put(101L, "A Module");
        activeModules.put(202L, "B Module");
        when(dashboardTargetViewQueryPort.findActiveModuleNames(10L)).thenReturn(activeModules);
        when(dashboardTargetViewQueryPort.findModuleMonthlyTargets(10L, currentYear)).thenReturn(List.of(
                new DashboardTargetViewQueryPort.ModuleMonthlyTargetRow(
                        101L,
                        new BigDecimal("10"), new BigDecimal("10"), new BigDecimal("10"), new BigDecimal("10"),
                        new BigDecimal("10"), new BigDecimal("10"), new BigDecimal("10"), new BigDecimal("10"),
                        new BigDecimal("10"), new BigDecimal("10"), new BigDecimal("10"), new BigDecimal("10"))));
        when(dashboardTargetViewQueryPort.findSnapshotMonthlyPotentialByModule(10L, currentYear)).thenReturn(List.of(
                new DashboardTargetViewQueryPort.ModuleMonthlyPotentialRow(
                        101L, "A Module", "KRW",
                        new BigDecimal("5"), new BigDecimal("5"), new BigDecimal("5"), new BigDecimal("5"),
                        new BigDecimal("5"), new BigDecimal("5"), new BigDecimal("5"), new BigDecimal("5"),
                        new BigDecimal("5"), new BigDecimal("5"), new BigDecimal("5"), new BigDecimal("5"))));

        TargetViewResponse response =
                dashboardTargetViewQueryService.getTargetView(10L, currentYear, CurrencyCode.KRW, "MONTH");

        assertThat(response.getScope().getPeriodType()).isEqualTo("MONTH");
        assertThat(response.getPotentialTrend().getPeriods()).hasSize(12);
        assertThat(response.getPotentialTrend().getAnnualTarget()).isEqualByComparingTo("120");
        assertThat(response.getPotentialTrend().getAnnualPotential()).isEqualByComparingTo("60");

        assertThat(response.getPotentialByModule().getItems()).hasSize(2);
        TargetViewResponse.ModuleItem aModule = response.getPotentialByModule().getItems().stream()
                .filter(i -> Long.valueOf(101L).equals(i.getModuleId()))
                .findFirst().orElseThrow();
        TargetViewResponse.ModuleItem bModule = response.getPotentialByModule().getItems().stream()
                .filter(i -> Long.valueOf(202L).equals(i.getModuleId()))
                .findFirst().orElseThrow();
        assertThat(aModule.getAnnualTarget()).isEqualByComparingTo("120");
        assertThat(aModule.getAnnualPotential()).isEqualByComparingTo("60");
        assertThat(bModule.getAnnualTarget()).isEqualByComparingTo("0");
        assertThat(bModule.getAnnualPotential()).isEqualByComparingTo("0");

        assertThat(response.getPotentialTrendTable().getTotalRow().getAnnualDiff()).isEqualByComparingTo("-60");
        assertThat(response.getPotentialTrendTable().getTotalRow().getDiffValues()).hasSize(12);

        verify(dashboardTargetViewQueryPort).findActiveModuleNames(10L);
        verify(dashboardTargetViewQueryPort).findModuleMonthlyTargets(10L, currentYear);
        verify(dashboardTargetViewQueryPort).findSnapshotMonthlyPotentialByModule(10L, currentYear);
    }

    @Test
    void getTargetView_acceptsLowerCaseQuarter_andReturnsQuarterPeriods() {
        int currentYear = AppClock.nowDateTime().getYear();
        when(dashboardTargetViewQueryPort.findActiveModuleNames(10L)).thenReturn(Map.of());
        when(dashboardTargetViewQueryPort.findModuleMonthlyTargets(10L, currentYear)).thenReturn(List.of());
        when(dashboardTargetViewQueryPort.findSnapshotMonthlyPotentialByModule(10L, currentYear)).thenReturn(List.of());

        TargetViewResponse response =
                dashboardTargetViewQueryService.getTargetView(10L, currentYear, CurrencyCode.KRW, "quarter");

        assertThat(response.getScope().getPeriodType()).isEqualTo("QUARTER");
        assertThat(response.getPotentialTrend().getPeriods()).containsExactly(1, 2, 3, 4);
        assertThat(response.getPotentialTrend().getTargetSeries()).hasSize(4);
        assertThat(response.getPotentialTrendTable().getPeriods()).containsExactly(1, 2, 3, 4);
    }
}

