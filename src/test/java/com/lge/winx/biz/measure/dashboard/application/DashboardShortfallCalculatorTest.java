package com.lge.winx.biz.measure.dashboard.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.lge.winx.biz.measure.dashboard.application.model.ShortfallResult;
import com.lge.winx.biz.measure.dashboard.persistence.port.DashboardHighRiskMeasuresQueryPort;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DashboardShortfallCalculatorTest {

    private DashboardShortfallCalculator calculator;
    private DashboardCurrencyConverter.RequestContext fx;

    @BeforeEach
    void setUp() {
        calculator = new DashboardShortfallCalculator();
        fx = mock(DashboardCurrencyConverter.RequestContext.class);
        // Default mock behavior: return input list as is (no conversion)
        when(fx.convertMonthly(any(), anyList())).thenAnswer(invocation -> invocation.getArgument(1));
    }

    @Test
    @DisplayName("Shortfall 계산 시 Potential-Plan 로직으로 부족만 남기고 내림차순 정렬된다")
    void calculateTopShortfalls_appliesCorrectLogicAndSorting() {
        // Given
        // Measure 1: Plan 100, Potential 80 -> potential-plan = -20 (Shortfall)
        // Measure 2: Plan 100, Potential 120 -> surplus (filtered out)
        // Measure 3: Plan 100, Potential 70 -> potential-plan = -30 (Bigger shortfall)
        
        List<DashboardHighRiskMeasuresQueryPort.ShortfallMonthlyRawRow> planRows = List.of(
                monthlyRow(1L, "M1", new BigDecimal("100")),
                monthlyRow(2L, "M2", new BigDecimal("100")),
                monthlyRow(3L, "M3", new BigDecimal("100"))
        );
        List<DashboardHighRiskMeasuresQueryPort.ShortfallMonthlyRawRow> potentialRows = List.of(
                monthlyRow(1L, "M1", new BigDecimal("80")),
                monthlyRow(2L, "M2", new BigDecimal("120")),
                monthlyRow(3L, "M3", new BigDecimal("70"))
        );

        // When
        List<ShortfallResult> results = calculator.calculateTopShortfalls(planRows, potentialRows, fx, 7);

        // Then
        assertThat(results).hasSize(2);

        assertThat(results.get(0).nodeMeasureId()).isEqualTo(3L);
        assertThat(results.get(0).annualDiff()).isEqualByComparingTo("-30");

        assertThat(results.get(1).nodeMeasureId()).isEqualTo(1L);
        assertThat(results.get(1).annualDiff()).isEqualByComparingTo("-20");
    }

    private DashboardHighRiskMeasuresQueryPort.ShortfallMonthlyRawRow monthlyRow(Long id, String name, BigDecimal amount) {
        return new DashboardHighRiskMeasuresQueryPort.ShortfallMonthlyRawRow(
                id, "T-"+id, "Mod", name, 100L, false, "KRW",
                amount, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO
        );
    }
}
