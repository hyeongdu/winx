package com.lge.winx.biz.measure.dashboard.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.biz.measure.dashboard.api.dto.ModuleTrendsResponse;
import com.lge.winx.biz.measure.dashboard.persistence.port.DashboardModuleTrendQueryPort;
import com.lge.winx.fx.domain.enums.CurrencyCode;
import com.lge.winx.shared.AppClock;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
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
        lenient().when(requestContext.convertMonthly(any(), anyList())).thenAnswer(invocation -> invocation.getArgument(1));
        lenient().when(requestContext.sumConvertedMonthly(any(), anyList())).thenAnswer(invocation -> {
            @SuppressWarnings("unchecked")
            List<BigDecimal> monthly = invocation.getArgument(1, List.class);
            return monthly.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        });
    }

    @Test
    @DisplayName("모듈 트렌드는 snapshot 2개월과 live 1개월을 ACT FC로 나눠 반환한다")
    void getModuleTrends_returnsSnapshotAndLiveActFcTrend() {
        LocalDateTime now = LocalDateTime.of(2026, 4, 9, 9, 0);
        int currentYear = now.getYear();

        Map<Long, String> activeModules = new LinkedHashMap<>();
        activeModules.put(101L, "Overhead");
        when(dashboardModuleTrendQueryPort.findActiveModuleNames(10L)).thenReturn(activeModules);
        when(dashboardModuleTrendQueryPort.findModuleMonthlyTargets(10L, currentYear)).thenReturn(List.of(
                new DashboardModuleTrendQueryPort.ModuleMonthlyTargetRow(
                        101L,
                        "KRW",
                        new BigDecimal("10"), new BigDecimal("10"), new BigDecimal("10"), new BigDecimal("10"),
                        new BigDecimal("10"), new BigDecimal("10"), new BigDecimal("10"), new BigDecimal("10"),
                        new BigDecimal("10"), new BigDecimal("10"), new BigDecimal("10"), new BigDecimal("10"))));
        when(dashboardModuleTrendQueryPort.findSnapshotCaptureMonths(10L, currentYear, CurrencyCode.KRW))
                .thenReturn(List.of("01", "02"));
        when(dashboardModuleTrendQueryPort.findSnapshotAnnualByModule(10L, currentYear, CurrencyCode.KRW, List.of("01", "02")))
                .thenReturn(List.of(
                        new DashboardModuleTrendQueryPort.ModuleSnapshotAnnualRow(
                                "01", 101L, "Overhead",
                                new BigDecimal("10"), new BigDecimal("20"), new BigDecimal("30"), new BigDecimal("40"),
                                new BigDecimal("50"), new BigDecimal("60"), new BigDecimal("70"), new BigDecimal("80"),
                                new BigDecimal("90"), new BigDecimal("100"), new BigDecimal("110"), new BigDecimal("120")),
                        new DashboardModuleTrendQueryPort.ModuleSnapshotAnnualRow(
                                "02", 101L, "Overhead",
                                new BigDecimal("20"), new BigDecimal("30"), new BigDecimal("40"), new BigDecimal("50"),
                                new BigDecimal("60"), new BigDecimal("70"), new BigDecimal("80"), new BigDecimal("90"),
                                new BigDecimal("100"), new BigDecimal("110"), new BigDecimal("120"), new BigDecimal("130"))));
        when(dashboardModuleTrendQueryPort.findLiveMonthlyPotentialByModule(10L, currentYear)).thenReturn(List.of(
                new DashboardModuleTrendQueryPort.ModuleMonthlyPotentialRow(
                        101L, "Overhead", "KRW",
                        new BigDecimal("30"), new BigDecimal("40"), new BigDecimal("50"), new BigDecimal("60"),
                        new BigDecimal("70"), new BigDecimal("80"), new BigDecimal("90"), new BigDecimal("100"),
                        new BigDecimal("110"), new BigDecimal("120"), new BigDecimal("130"), new BigDecimal("140"))));

        try (MockedStatic<AppClock> appClock = mockClock(now)) {
            ModuleTrendsResponse response =
                    dashboardModuleTrendsQueryService.getModuleTrends(10L, currentYear, 3, CurrencyCode.KRW);

            assertThat(response.getMonths()).containsExactly("2026-01", "2026-02", "2026-03");
            assertThat(response.getItems()).hasSize(1);

            ModuleTrendsResponse.ModuleTrendItem item = response.getItems().get(0);
            assertThat(item.getModuleId()).isEqualTo(101L);
            assertThat(item.getTarget()).isEqualByComparingTo("120");
            assertThat(item.getTrend()).hasSize(3);

            assertThat(item.getTrend().get(0).getActual()).isEqualByComparingTo("10");
            assertThat(item.getTrend().get(0).getForecast()).isEqualByComparingTo("770");
            assertThat(item.getTrend().get(1).getActual()).isEqualByComparingTo("50");
            assertThat(item.getTrend().get(1).getForecast()).isEqualByComparingTo("850");
            assertThat(item.getTrend().get(2).getActual()).isEqualByComparingTo("120");
            assertThat(item.getTrend().get(2).getForecast()).isEqualByComparingTo("900");
        }

        verify(dashboardModuleTrendQueryPort).findActiveModuleNames(10L);
        verify(dashboardModuleTrendQueryPort).findModuleMonthlyTargets(10L, currentYear);
        verify(dashboardModuleTrendQueryPort).findSnapshotCaptureMonths(10L, currentYear, CurrencyCode.KRW);
        verify(dashboardModuleTrendQueryPort)
                .findSnapshotAnnualByModule(10L, currentYear, CurrencyCode.KRW, List.of("01", "02"));
        verify(dashboardModuleTrendQueryPort).findLiveMonthlyPotentialByModule(10L, currentYear);
    }

    private MockedStatic<AppClock> mockClock(LocalDateTime now) {
        MockedStatic<AppClock> appClock = mockStatic(AppClock.class);
        appClock.when(AppClock::nowDateTime).thenReturn(now);
        appClock.when(AppClock::getDefaultZoneId).thenReturn(ZoneId.of("Asia/Seoul"));
        return appClock;
    }
}
