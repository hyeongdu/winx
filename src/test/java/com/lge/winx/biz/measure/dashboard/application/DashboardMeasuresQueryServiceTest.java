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

import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalCountForApproverUseCase;
import com.lge.winx.biz.measure.dashboard.api.dto.DashboardMeasuresResponse;
import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionMonitoringTotalStatusResponse;
import com.lge.winx.biz.measure.dashboard.application.port.SubmissionMonitoringQueryUseCase;
import com.lge.winx.biz.measure.dashboard.persistence.port.DashboardMeasureQueryPort;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.fx.domain.enums.CurrencyCode;
import com.lge.winx.shared.AppClock;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
class DashboardMeasuresQueryServiceTest {

    @Mock
    private DashboardMeasureQueryPort dashboardMeasureQueryPort;

    @Mock
    private MeasureApprovalCountForApproverUseCase measureApprovalCountForApproverUseCase;

    @Mock
    private DashboardCurrencyConverter dashboardCurrencyConverter;

    @Mock
    private DashboardCurrencyConverter.RequestContext requestContext;

    @Mock
    private SubmissionMonitoringQueryUseCase submissionMonitoringQueryUseCase;

    @InjectMocks
    private DashboardMeasuresQueryService dashboardMeasuresQueryService;

    @BeforeEach
    void setUpSecurityContext() {
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken("1001", "N/A"));
        lenient().when(dashboardCurrencyConverter.newContext(anyLong(), anyInt(), any())).thenReturn(requestContext);
        lenient().when(requestContext.sumConvertedMonthly(any(), anyList())).thenAnswer(invocation -> {
            @SuppressWarnings("unchecked")
            List<BigDecimal> monthly = invocation.getArgument(1, List.class);
            return monthly.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        });
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("공통 대시보드 집계 조회 시 MoM 변화량과 비어 있는 모듈 정보를 함께 응답한다")
    void getCommonMeasures_returnsMomDeltaAndEmptyModuleInfo() {
        // Given
        LocalDateTime now = LocalDateTime.of(2026, 4, 14, 9, 0);
        int currentYear = now.getYear();

        when(dashboardMeasureQueryPort.findSnapshotPotentialByCurrency(10L, currentYear)).thenReturn(List.of(
                new DashboardMeasureQueryPort.CurrencyMonthlyAmountRow(
                        "KRW",
                        new BigDecimal("250"), new BigDecimal("250"), new BigDecimal("250"), new BigDecimal("250"),
                        new BigDecimal("250"), new BigDecimal("250"), new BigDecimal("250"), new BigDecimal("250"),
                        new BigDecimal("250"), new BigDecimal("250"), new BigDecimal("250"), new BigDecimal("250"))));
        when(dashboardMeasureQueryPort.findModuleTargetMonthlyTotal(10L, currentYear)).thenReturn(
                List.of(new DashboardMeasureQueryPort.CurrencyMonthlyAmountRow(
                        "USD",
                        new BigDecimal("208.3333"), new BigDecimal("208.3333"), new BigDecimal("208.3333"), new BigDecimal("208.3333"),
                        new BigDecimal("208.3333"), new BigDecimal("208.3333"), new BigDecimal("208.3333"), new BigDecimal("208.3333"),
                        new BigDecimal("208.3333"), new BigDecimal("208.3333"), new BigDecimal("208.3333"), new BigDecimal("208.3337"))));
        when(dashboardMeasureQueryPort.countSnapshotMeasures(10L, currentYear)).thenReturn(4L);
        when(dashboardMeasureQueryPort.findSnapshotLevelCounts(10L, currentYear)).thenReturn(List.of(
                new DashboardMeasureQueryPort.LevelCountRow(MeasureLevelCode.IL1.getCode(), 1L),
                new DashboardMeasureQueryPort.LevelCountRow(MeasureLevelCode.IL2.getCode(), 2L),
                new DashboardMeasureQueryPort.LevelCountRow(MeasureLevelCode.IL3.getCode(), 1L)));
        when(dashboardMeasureQueryPort.findSnapshotModuleCounts(10L, currentYear)).thenReturn(List.of(
                new DashboardMeasureQueryPort.ModuleCountRow(101L, "Module A", 3L)));
        when(dashboardMeasureQueryPort.findActiveModuleNames(10L)).thenReturn(Map.of(
                101L, "Module A",
                202L, "Module B"));
        when(dashboardMeasureQueryPort.countSnapshotMeasuresByOwner(10L, currentYear, 1001L)).thenReturn(4L);
        when(dashboardMeasureQueryPort.findSnapshotPotentialByOwnerAndCurrency(10L, currentYear, 1001L)).thenReturn(List.of(
                new DashboardMeasureQueryPort.CurrencyMonthlyAmountRow(
                        "KRW",
                        new BigDecimal("10"), new BigDecimal("10"), new BigDecimal("10"), new BigDecimal("10"),
                        new BigDecimal("10"), new BigDecimal("10"), new BigDecimal("10"), new BigDecimal("10"),
                        new BigDecimal("10"), new BigDecimal("10"), new BigDecimal("10"), new BigDecimal("30"))));
        when(measureApprovalCountForApproverUseCase.myApprovalCount(10L, currentYear)).thenReturn(6L);
        SubmissionMonitoringTotalStatusResponse totalStatus =
                SubmissionMonitoringTotalStatusResponse.of(30L, 18L, new BigDecimal("60"));
        when(submissionMonitoringQueryUseCase.getTotalSubmissionStatus(10L)).thenReturn(totalStatus);

        when(dashboardMeasureQueryPort.findForecastCaptureMonths(10L, currentYear)).thenReturn(List.of("02"));
        when(dashboardMeasureQueryPort.findForecastMeasureSnapshotRows(10L, currentYear, 2)).thenReturn(List.of(
                new DashboardMeasureQueryPort.ForecastMeasureSnapshotRow(10001L, 101L, MeasureLevelCode.IL1.getCode()),
                new DashboardMeasureQueryPort.ForecastMeasureSnapshotRow(10002L, 101L, MeasureLevelCode.IL2.getCode())));

        // When
        DashboardMeasuresResponse response;
        try (MockedStatic<AppClock> appClock = mockClock(now)) {
            response = dashboardMeasuresQueryService.getCommonMeasures(10L, currentYear, CurrencyCode.KRW);
        }

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getTotalMeasures().getMomDelta()).isEqualTo(2L);
        assertThat(response.getMyApprovals().getMyApprovalCount()).isEqualTo(6L);
        assertThat(response.getMonthlyUpdateSubmission().getTotalCount()).isEqualTo(30L);
        assertThat(response.getMonthlyUpdateSubmission().getSubmittedCount()).isEqualTo(18L);
        assertThat(response.getMonthlyUpdateSubmission().getSubmissionRate()).isEqualTo(60);

        DashboardMeasuresResponse.LevelItem il1 = response.getLevelDonut().getItems().stream()
                .filter(i -> MeasureLevelCode.IL1.getCode().equals(i.getLevelCode()))
                .findFirst()
                .orElseThrow();
        DashboardMeasuresResponse.LevelItem il2 = response.getLevelDonut().getItems().stream()
                .filter(i -> MeasureLevelCode.IL2.getCode().equals(i.getLevelCode()))
                .findFirst()
                .orElseThrow();
        DashboardMeasuresResponse.LevelItem il3 = response.getLevelDonut().getItems().stream()
                .filter(i -> MeasureLevelCode.IL3.getCode().equals(i.getLevelCode()))
                .findFirst()
                .orElseThrow();
        assertThat(il1.getMomDelta()).isEqualTo(0L);
        assertThat(il2.getMomDelta()).isEqualTo(1L);
        assertThat(il3.getMomDelta()).isEqualTo(1L);

        DashboardMeasuresResponse.ModuleItem moduleA = response.getModuleDonut().getItems().stream()
                .filter(i -> Long.valueOf(101L).equals(i.getModuleId()))
                .findFirst()
                .orElseThrow();
        DashboardMeasuresResponse.ModuleItem moduleB = response.getModuleDonut().getItems().stream()
                .filter(i -> Long.valueOf(202L).equals(i.getModuleId()))
                .findFirst()
                .orElseThrow();
        assertThat(moduleA.getMomDelta()).isEqualTo(1L);
        assertThat(moduleB.getModuleName()).isEqualTo("Module B");
        assertThat(moduleB.getCount()).isEqualTo(0L);
        assertThat(moduleB.getMomDelta()).isEqualTo(0L);

        verify(dashboardMeasureQueryPort).findForecastCaptureMonths(10L, currentYear);
        verify(dashboardMeasureQueryPort).findForecastMeasureSnapshotRows(10L, currentYear, 2);
        verify(measureApprovalCountForApproverUseCase).myApprovalCount(10L, currentYear);
        verify(submissionMonitoringQueryUseCase).getTotalSubmissionStatus(10L);
    }

    private MockedStatic<AppClock> mockClock(LocalDateTime now) {
        MockedStatic<AppClock> appClock = mockStatic(AppClock.class);
        appClock.when(AppClock::nowDateTime).thenReturn(now);
        appClock.when(AppClock::getDefaultZoneId).thenReturn(ZoneId.of("Asia/Seoul"));
        return appClock;
    }
}

