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
import com.lge.winx.biz.measure.dashboard.api.dto.HighRiskIdleResponse;
import com.lge.winx.biz.measure.dashboard.api.dto.HighRiskOverdueResponse;
import com.lge.winx.biz.measure.dashboard.api.dto.HighRiskShortfallResponse;
import com.lge.winx.biz.measure.dashboard.application.model.ShortfallResult;
import com.lge.winx.biz.measure.dashboard.persistence.port.DashboardHighRiskMeasuresQueryPort;
import com.lge.winx.common.api.dto.ComCodeResponse;
import com.lge.winx.common.application.port.ComCodeQueryUseCase;
import com.lge.winx.fx.domain.enums.CurrencyCode;
import com.lge.winx.shared.AppClock;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DashboardHighRiskMeasuresQueryServiceTest {

    @Mock
    private DashboardHighRiskMeasuresQueryPort dashboardHighRiskMeasuresQueryPort;

    @Mock
    private DashboardCurrencyConverter dashboardCurrencyConverter;

    @Mock
    private DashboardCurrencyConverter.RequestContext requestContext;

    @Mock
    private DashboardShortfallCalculator dashboardShortfallCalculator;

    @Mock
    private UserExistenceUseCase userExistenceUseCase;

    @Mock
    private ComCodeQueryUseCase comCodeQueryUseCase;

    @InjectMocks
    private DashboardHighRiskMeasuresQueryService dashboardHighRiskMeasuresQueryService;

    @BeforeEach
    void setUp() {
        lenient().when(dashboardCurrencyConverter.newContext(anyLong(), anyInt(), any())).thenReturn(requestContext);
        lenient().when(requestContext.convertMonthly(any(), anyList())).thenAnswer(invocation -> invocation.getArgument(1));
        lenient().when(userExistenceUseCase.findAllById(anyList())).thenReturn(List.of());
        lenient().when(comCodeQueryUseCase.getPositions("ko")).thenReturn(List.of());
    }

    @Test
    @DisplayName("Idle High Risk 조회 시 기본 size를 적용하고 null 담당자 정보를 그대로 응답한다")
    void getIdleMeasures_whenSizeMissing_returnsDefaultSizeWithNullOwner() {
        // Given
        int currentYear = AppClock.nowDateTime().getYear();
        when(userExistenceUseCase.findAllById(List.of(100L)))
                .thenReturn(List.of(user(100L, "Alice", "P001")));
        when(comCodeQueryUseCase.getPositions("ko"))
                .thenReturn(List.of(new ComCodeResponse("P001", "책임")));
        when(dashboardHighRiskMeasuresQueryPort.findIdleTopMeasures(10L, currentYear, 7))
                .thenReturn(List.of(
                        new DashboardHighRiskMeasuresQueryPort.IdleRow(
                                1L, "M000001", "M1", "Measure A", "01", 100L, false,
                                LocalDateTime.of(currentYear, 1, 5, 10, 0))));

        // When
        HighRiskIdleResponse response = dashboardHighRiskMeasuresQueryService.getIdleMeasures(10L, currentYear, null, "ko");

        // Then
        assertThat(response.getScope().getSize()).isEqualTo(7);
        assertThat(response.getItems()).hasSize(1);
        assertThat(response.getItems().get(0).getMeasureLevelCode()).isEqualTo("01");
        assertThat(response.getItems().get(0).getOwnerName()).isEqualTo("Alice");
        assertThat(response.getItems().get(0).getOwnerPositionName()).isEqualTo("책임");
        verify(dashboardHighRiskMeasuresQueryPort).findIdleTopMeasures(10L, currentYear, 7);
    }

    @Test
    @DisplayName("Shortfall High Risk 조회 시 계산된 shortfall 목록을 응답한다")
    void getShortfallMeasures_returnsCalculatedShortfallItems() {
        // Given
        int currentYear = AppClock.nowDateTime().getYear();
        when(userExistenceUseCase.findAllById(List.of(100L)))
                .thenReturn(List.of(user(100L, "Alice", "P001")));
        when(comCodeQueryUseCase.getPositions("ko"))
                .thenReturn(List.of(new ComCodeResponse("P001", "책임")));

        when(dashboardHighRiskMeasuresQueryPort.findShortfallPlanMonthlyByMeasure(10L, currentYear))
                .thenReturn(List.of(
                        monthlyRow(1L, "M000001", "M1", "A", 100L, "KRW", new BigDecimal("10")),
                        monthlyRow(2L, "M000002", "M2", "B", 200L, "KRW", new BigDecimal("5"))));
        when(dashboardHighRiskMeasuresQueryPort.findShortfallPotentialMonthlyByMeasure(10L, currentYear))
                .thenReturn(List.of(
                        monthlyRow(1L, "M000001", "M1", "A", 100L, "KRW", new BigDecimal("8")),
                        monthlyRow(2L, "M000002", "M2", "B", 200L, "KRW", new BigDecimal("7"))));
        when(dashboardShortfallCalculator.calculateTopShortfalls(anyList(), anyList(), any(), anyInt()))
                .thenReturn(List.of(new ShortfallResult(
                        1L,
                        "M000001",
                        "M1",
                        "A",
                        100L,
                        false,
                        "Alice",
                        new BigDecimal("120"),
                        new BigDecimal("96"))));

        // When
        HighRiskShortfallResponse response =
                dashboardHighRiskMeasuresQueryService.getShortfallMeasures(10L, currentYear, CurrencyCode.KRW, 7, "ko");

        // Then
        assertThat(response.getItems()).hasSize(1);
        assertThat(response.getItems().get(0).getNodeMeasureId()).isEqualTo(1L);
        assertThat(response.getItems().get(0).getOwnerPositionName()).isEqualTo("책임");
        assertThat(response.getItems().get(0).getAnnualDiff()).isEqualByComparingTo("-24");
    }

    @Test
    @DisplayName("Overdue High Risk 조회 시 지연 일자와 scope 정보를 응답한다")
    void getOverdueMeasures_returnsOverdueItemsWithScope() {
        // Given
        int currentYear = AppClock.nowDateTime().getYear();
        when(userExistenceUseCase.findAllById(List.of(100L)))
                .thenReturn(List.of(user(100L, "Alice", "P001")));
        when(comCodeQueryUseCase.getPositions("ko"))
                .thenReturn(List.of(new ComCodeResponse("P001", "책임")));
        when(dashboardHighRiskMeasuresQueryPort.findOverdueTopMeasures(10L, currentYear, 5))
                .thenReturn(List.of(new DashboardHighRiskMeasuresQueryPort.OverdueRow(
                        1L,
                        "M000001",
                        "M1",
                        "Measure A",
                        100L,
                        false,
                        LocalDate.of(currentYear, 2, 1),
                        LocalDate.of(currentYear, 2, 10),
                        9)));

        // When
        HighRiskOverdueResponse response = dashboardHighRiskMeasuresQueryService.getOverdueMeasures(10L, currentYear, 5, "ko");

        // Then
        assertThat(response.getScope().getSize()).isEqualTo(5);
        assertThat(response.getItems()).hasSize(1);
        assertThat(response.getItems().get(0).getOwnerPositionName()).isEqualTo("책임");
        assertThat(response.getItems().get(0).getDiffEndDay()).isEqualTo(9);
    }

    private User user(Long id, String name, String positionCode) {
        User user = new User();
        user.setId(id);
        user.setName(name);
        user.setPositionCode(positionCode);
        return user;
    }

    private DashboardHighRiskMeasuresQueryPort.ShortfallMonthlyRawRow monthlyRow(
            Long measureId,
            String trackingId,
            String moduleName,
            String measureName,
            Long ownerId,
            String currency,
            BigDecimal eachMonthAmount) {
        return new DashboardHighRiskMeasuresQueryPort.ShortfallMonthlyRawRow(
                measureId,
                trackingId,
                moduleName,
                measureName,
                ownerId,
                false,
                currency,
                eachMonthAmount,
                eachMonthAmount,
                eachMonthAmount,
                eachMonthAmount,
                eachMonthAmount,
                eachMonthAmount,
                eachMonthAmount,
                eachMonthAmount,
                eachMonthAmount,
                eachMonthAmount,
                eachMonthAmount,
                eachMonthAmount);
    }
}
