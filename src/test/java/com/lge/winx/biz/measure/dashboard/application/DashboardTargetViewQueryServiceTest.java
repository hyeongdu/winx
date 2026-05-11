package com.lge.winx.biz.measure.dashboard.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.measure.dashboard.api.dto.TargetViewMeasureListResponse;
import com.lge.winx.biz.measure.dashboard.api.dto.TargetViewResponse;
import com.lge.winx.biz.measure.dashboard.persistence.port.DashboardTargetViewQueryPort;
import com.lge.winx.fx.domain.enums.CurrencyCode;
import com.lge.winx.shared.AppClock;
import java.math.BigDecimal;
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
class DashboardTargetViewQueryServiceTest {

    @Mock
    private DashboardTargetViewQueryPort dashboardTargetViewQueryPort;

    @Mock
    private DashboardCurrencyConverter dashboardCurrencyConverter;

    @Mock
    private DashboardCurrencyConverter.RequestContext requestContext;

    @Mock
    private UserExistenceUseCase userExistenceUseCase;

    @InjectMocks
    private DashboardTargetViewQueryService dashboardTargetViewQueryService;

    @org.junit.jupiter.api.BeforeEach
    void setUp() {
        lenient().when(dashboardCurrencyConverter.newContext(anyLong(), anyInt(), any())).thenReturn(requestContext);
        lenient().when(requestContext.convertMonthly(any(), anyList())).thenAnswer(invocation -> invocation.getArgument(1));
        lenient().when(requestContext.convertAmountAtMonth(any(), any(), anyInt())).thenAnswer(invocation -> invocation.getArgument(1));
        lenient().when(userExistenceUseCase.findAllById(anyList())).thenReturn(List.of());
    }

    @Test
    @DisplayName("월별 Target View 조회 시 비어 있는 활성 모듈도 0 값으로 채워 응답한다")
    void getTargetView_whenMonthPeriod_returnsMonthlyResponseIncludingEmptyActiveModules() {
        // Given
        int currentYear = AppClock.nowDateTime().getYear();

        Map<Long, String> activeModules = new LinkedHashMap<>();
        activeModules.put(101L, "A Module");
        activeModules.put(202L, "B Module");
        when(dashboardTargetViewQueryPort.findActiveModuleNames(10L)).thenReturn(activeModules);
        when(dashboardTargetViewQueryPort.findModuleMonthlyTargets(10L, currentYear)).thenReturn(List.of(
                new DashboardTargetViewQueryPort.ModuleMonthlyTargetRow(
                        101L,
                        "USD",
                        new BigDecimal("10"), new BigDecimal("10"), new BigDecimal("10"), new BigDecimal("10"),
                        new BigDecimal("10"), new BigDecimal("10"), new BigDecimal("10"), new BigDecimal("10"),
                        new BigDecimal("10"), new BigDecimal("10"), new BigDecimal("10"), new BigDecimal("10"))));
        when(dashboardTargetViewQueryPort.findSnapshotMonthlyPotentialByModule(10L, currentYear)).thenReturn(List.of(
                new DashboardTargetViewQueryPort.ModuleMonthlyPotentialRow(
                        101L, "A Module", "KRW",
                        new BigDecimal("5"), new BigDecimal("5"), new BigDecimal("5"), new BigDecimal("5"),
                        new BigDecimal("5"), new BigDecimal("5"), new BigDecimal("5"), new BigDecimal("5"),
                        new BigDecimal("5"), new BigDecimal("5"), new BigDecimal("5"), new BigDecimal("5"))));

        // When
        TargetViewResponse response =
                dashboardTargetViewQueryService.getTargetView(10L, currentYear, CurrencyCode.KRW, "MONTH");

        // Then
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
    @DisplayName("분기별 Target View 조회 시 quarter 요청을 분기 기준 응답으로 반환한다")
    void getTargetView_whenQuarterPeriod_returnsQuarterResponse() {
        // Given
        int currentYear = AppClock.nowDateTime().getYear();
        when(dashboardTargetViewQueryPort.findActiveModuleNames(10L)).thenReturn(Map.of());
        when(dashboardTargetViewQueryPort.findModuleMonthlyTargets(10L, currentYear)).thenReturn(List.of());
        when(dashboardTargetViewQueryPort.findSnapshotMonthlyPotentialByModule(10L, currentYear)).thenReturn(List.of());

        // When
        TargetViewResponse response =
                dashboardTargetViewQueryService.getTargetView(10L, currentYear, CurrencyCode.KRW, "quarter");

        // Then
        assertThat(response.getScope().getPeriodType()).isEqualTo("QUARTER");
        assertThat(response.getPotentialTrend().getPeriods()).containsExactly(1, 2, 3, 4);
        assertThat(response.getPotentialTrend().getTargetSeries()).hasSize(4);
        assertThat(response.getPotentialTrendTable().getPeriods()).containsExactly(1, 2, 3, 4);
    }

    @Test
    @DisplayName("Target View Act/FC 셀 Measure 목록 조회 시 선택한 periodNo 기준 목록을 응답한다")
    void getTargetViewMeasures_whenPeriodNoSelected_returnsMeasuresForSelectedPeriod() {
        // Given
        int currentYear = AppClock.nowDateTime().getYear();
        when(dashboardTargetViewQueryPort.findTargetViewMeasureSlice(10L, currentYear, 101L, 12, 12, null, 20))
                .thenReturn(new DashboardTargetViewQueryPort.MeasureListSlice(
                        false,
                        null,
                        List.of(new DashboardTargetViewQueryPort.MeasureListItemRow(
                                1L, "M-0001", "A", 7L, true, "00", "KRW",
                                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("10")))));
        User user = new User();
        user.setId(7L);
        user.setName("Alice");
        when(userExistenceUseCase.findAllById(List.of(7L))).thenReturn(List.of(user));

        // When
        TargetViewMeasureListResponse response = dashboardTargetViewQueryService.getTargetViewMeasures(
                10L, currentYear, CurrencyCode.KRW, "MONTH", 12, 101L, null, 20);

        // Then
        assertThat(response.getItems()).hasSize(1);
        assertThat(response.getItems().get(0).getTrackingId()).isEqualTo("M-0001");
        assertThat(response.getItems().get(0).getMeasureOwnerName()).isEqualTo("Alice");
        assertThat(response.getItems().get(0).getIsSecure()).isTrue();
        assertThat(response.getItems().get(0).getMeasureStatusName()).isEqualTo("Started");
        assertThat(response.getSlice().isHasNext()).isFalse();
    }

    @Test
    @DisplayName("Target View Act/FC 셀 Measure 목록 조회 시 periodNo가 없으면 연간 범위로 응답한다")
    void getTargetViewMeasures_whenPeriodNoMissing_returnsMeasuresForAnnualRange() {
        // Given
        int currentYear = AppClock.nowDateTime().getYear();
        when(dashboardTargetViewQueryPort.findTargetViewMeasureSlice(10L, currentYear, null, 1, 12, null, 20))
                .thenReturn(new DashboardTargetViewQueryPort.MeasureListSlice(false, null, List.of()));

        // When
        TargetViewMeasureListResponse response = dashboardTargetViewQueryService.getTargetViewMeasures(
                10L, currentYear, CurrencyCode.KRW, "MONTH", null, null, null, 20);

        // Then
        assertThat(response.getItems()).isEmpty();
        assertThat(response.getScope().getPeriodNo()).isNull();
    }
}
