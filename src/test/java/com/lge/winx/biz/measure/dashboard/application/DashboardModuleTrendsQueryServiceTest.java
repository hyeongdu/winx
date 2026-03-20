package com.lge.winx.biz.measure.dashboard.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.biz.measure.dashboard.api.dto.ModuleTrendsResponse;
import com.lge.winx.biz.measure.dashboard.persistence.port.DashboardModuleTrendQueryPort;
import com.lge.winx.fx.domain.enums.CurrencyCode;
import com.lge.winx.shared.AppClock;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DashboardModuleTrendsQueryServiceTest {

    @Mock
    private DashboardModuleTrendQueryPort dashboardModuleTrendQueryPort;

    @Mock
    private DashboardCurrencyConverter dashboardCurrencyConverter;

    @Mock
    private DashboardCurrencyConverter.RequestContext requestContext;

    @InjectMocks
    private DashboardModuleTrendsQueryService dashboardModuleTrendsQueryService;

    @org.junit.jupiter.api.BeforeEach
    void setUp() {
        lenient().when(dashboardCurrencyConverter.newContext(anyLong(), anyInt(), any())).thenReturn(requestContext);
        lenient().when(requestContext.convertAmountAtMonth(any(), any(), anyInt()))
                .thenAnswer(invocation -> invocation.getArgument(1));
        lenient().when(requestContext.sumConvertedMonthly(any(), anyList())).thenAnswer(invocation -> {
            @SuppressWarnings("unchecked")
            List<BigDecimal> monthly = invocation.getArgument(1, List.class);
            return monthly.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        });
    }

    @Test
    @DisplayName("모듈별 월간 Potential 트렌드 조회 시 기본 기간을 적용하고 모듈명 순으로 응답한다")
    void getModuleTrends_returnsSortedItemsWithDefaultPeriod() {
        // Given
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
        when(dashboardModuleTrendQueryPort.findModuleMonthlyTargets(10L, currentYear)).thenReturn(List.of(
                new DashboardModuleTrendQueryPort.ModuleMonthlyTargetRow(
                        101L,
                        "USD",
                        new BigDecimal("75"), new BigDecimal("75"), new BigDecimal("75"), new BigDecimal("75"),
                        new BigDecimal("75"), new BigDecimal("75"), new BigDecimal("75"), new BigDecimal("75"),
                        new BigDecimal("75"), new BigDecimal("75"), new BigDecimal("75"), new BigDecimal("75")),
                new DashboardModuleTrendQueryPort.ModuleMonthlyTargetRow(
                        202L,
                        "KRW",
                        new BigDecimal("58.3333"), new BigDecimal("58.3333"), new BigDecimal("58.3333"), new BigDecimal("58.3333"),
                        new BigDecimal("58.3333"), new BigDecimal("58.3333"), new BigDecimal("58.3333"), new BigDecimal("58.3333"),
                        new BigDecimal("58.3333"), new BigDecimal("58.3333"), new BigDecimal("58.3333"), new BigDecimal("58.3337"))));
        when(dashboardModuleTrendQueryPort.findSnapshotMonthlyPotentialByModule(10L, currentYear)).thenReturn(List.of(
                new DashboardModuleTrendQueryPort.ModuleMonthlyPotentialRow(
                        101L, "VAVE", "KRW",
                        new BigDecimal("10"), new BigDecimal("20"), new BigDecimal("30"), new BigDecimal("40"),
                        new BigDecimal("50"), new BigDecimal("60"), new BigDecimal("70"), new BigDecimal("80"),
                        new BigDecimal("90"), new BigDecimal("100"), new BigDecimal("110"), new BigDecimal("120"))));

        // When
        ModuleTrendsResponse response = dashboardModuleTrendsQueryService.getModuleTrends(10L, null, null, CurrencyCode.KRW);

        // Then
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
        verify(dashboardModuleTrendQueryPort).findModuleMonthlyTargets(10L, currentYear);
        verify(dashboardModuleTrendQueryPort).findSnapshotMonthlyPotentialByModule(10L, currentYear);
    }
}

