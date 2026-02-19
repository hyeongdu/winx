package com.lge.winx.biz.measure.dashboard.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.lge.winx.biz.measure.dashboard.api.dto.ModuleTrendsResponse;
import com.lge.winx.biz.measure.dashboard.persistence.port.DashboardModuleTrendQueryPort;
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
class DashboardModuleTrendsQueryServiceTest {

    @Mock
    private DashboardModuleTrendQueryPort dashboardModuleTrendQueryPort;

    @InjectMocks
    private DashboardModuleTrendsQueryService dashboardModuleTrendsQueryService;

    @Test
    void getModuleTrends_throwsWhenBusinessIdIsNull() {
        assertThrows(CustomApiException.class,
                () -> dashboardModuleTrendsQueryService.getModuleTrends(null, null, 3));
    }

    @Test
    void getModuleTrends_throwsWhenMonthsOutOfRange() {
        assertThrows(CustomApiException.class,
                () -> dashboardModuleTrendsQueryService.getModuleTrends(10L, null, 0));
        assertThrows(CustomApiException.class,
                () -> dashboardModuleTrendsQueryService.getModuleTrends(10L, null, 13));
    }

    @Test
    void getModuleTrends_throwsWhenYearIsNotCurrentYear() {
        int nonCurrentYear = AppClock.nowDateTime().getYear() - 1;

        assertThrows(CustomApiException.class,
                () -> dashboardModuleTrendsQueryService.getModuleTrends(10L, nonCurrentYear, 3));
        verifyNoInteractions(dashboardModuleTrendQueryPort);
    }

    @Test
    void getModuleTrends_defaultsYearAndMonths_andBuildsSortedItems() {
        LocalDateTime now = AppClock.nowDateTime();
        int currentYear = now.getYear();
        int currentMonth = now.getMonthValue();
        int expectedMonthsSize = Math.min(3, currentMonth);
        String expectedFirstMonth = String.format("%04d-%02d", currentYear, currentMonth - expectedMonthsSize + 1);
        String expectedLastMonth = String.format("%04d-%02d", currentYear, currentMonth);

        Map<Long, String> activeModules = new LinkedHashMap<>();
        activeModules.put(101L, "VAVE");
        activeModules.put(202L, "A/H");
        when(dashboardModuleTrendQueryPort.findActiveModuleNames(10L)).thenReturn(activeModules);
        when(dashboardModuleTrendQueryPort.findModuleTargets(10L, currentYear)).thenReturn(Map.of(
                101L, new BigDecimal("900"),
                202L, new BigDecimal("700")));
        when(dashboardModuleTrendQueryPort.findSnapshotMonthlyPotentialByModule(10L, currentYear)).thenReturn(List.of(
                new DashboardModuleTrendQueryPort.ModuleMonthlyPotentialRow(
                        101L, "VAVE",
                        new BigDecimal("10"), new BigDecimal("20"), new BigDecimal("30"), new BigDecimal("40"),
                        new BigDecimal("50"), new BigDecimal("60"), new BigDecimal("70"), new BigDecimal("80"),
                        new BigDecimal("90"), new BigDecimal("100"), new BigDecimal("110"), new BigDecimal("120"))));

        ModuleTrendsResponse response = dashboardModuleTrendsQueryService.getModuleTrends(10L, null, null);

        assertThat(response).isNotNull();
        assertThat(response.getMonths()).hasSize(expectedMonthsSize);
        assertThat(response.getMonths().get(0)).isEqualTo(expectedFirstMonth);
        assertThat(response.getMonths().get(response.getMonths().size() - 1)).isEqualTo(expectedLastMonth);

        assertThat(response.getItems()).hasSize(2);
        assertThat(response.getItems().get(0).getModuleName()).isEqualTo("A/H");
        assertThat(response.getItems().get(1).getModuleName()).isEqualTo("VAVE");

        ModuleTrendsResponse.ModuleTrendItem ah = response.getItems().get(0);
        ModuleTrendsResponse.ModuleTrendItem vave = response.getItems().get(1);
        assertThat(ah.getModuleId()).isEqualTo(202L);
        assertThat(ah.getTarget()).isEqualByComparingTo("700");
        assertThat(ah.getTrend()).hasSize(expectedMonthsSize);
        assertThat(ah.getTrend()).allMatch(p -> p.getPotential().compareTo(BigDecimal.ZERO) == 0);

        assertThat(vave.getModuleId()).isEqualTo(101L);
        assertThat(vave.getTarget()).isEqualByComparingTo("900");
        assertThat(vave.getTrend()).hasSize(expectedMonthsSize);
        assertThat(vave.getTrend().get(vave.getTrend().size() - 1).getPotential())
                .isEqualByComparingTo(new BigDecimal(String.valueOf(currentMonth * 10)));

        verify(dashboardModuleTrendQueryPort).findActiveModuleNames(10L);
        verify(dashboardModuleTrendQueryPort).findModuleTargets(10L, currentYear);
        verify(dashboardModuleTrendQueryPort).findSnapshotMonthlyPotentialByModule(10L, currentYear);
    }
}
