package com.lge.winx.biz.measure.dashboard.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalCountForApproverUseCase;
import com.lge.winx.biz.measure.dashboard.api.dto.DashboardMeasuresResponse;
import com.lge.winx.biz.measure.dashboard.persistence.port.DashboardMeasureQueryPort;
import com.lge.winx.common.enums.ComMeasureChangeTypeCode;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.fx.domain.enums.CurrencyCode;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.exception.CustomApiException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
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
    void getCommonMeasures_throwsWhenBusinessIdIsNull() {
        assertThrows(CustomApiException.class,
                () -> dashboardMeasuresQueryService.getCommonMeasures(null, 2026, CurrencyCode.KRW));
    }

    @Test
    void getCommonMeasures_nonCurrentYear_throwsInvalidRequest() {
        int nonCurrentYear = AppClock.nowDateTime().getYear() - 1;

        assertThrows(CustomApiException.class,
                () -> dashboardMeasuresQueryService.getCommonMeasures(10L, nonCurrentYear, CurrencyCode.KRW));
        verifyNoInteractions(dashboardMeasureQueryPort);
    }

    @Test
    void getCommonMeasures_currentYear_appliesMomDeltaAndFillsMissingModuleName() {
        int currentYear = AppClock.nowDateTime().getYear();
        LocalDateTime now = AppClock.nowDateTime();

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
        when(dashboardMeasureQueryPort.countSnapshotMeasures(10L, currentYear)).thenReturn(30L);
        when(dashboardMeasureQueryPort.findSnapshotLevelCounts(10L, currentYear)).thenReturn(List.of(
                new DashboardMeasureQueryPort.LevelCountRow(MeasureLevelCode.IL2.getCode(), 10L),
                new DashboardMeasureQueryPort.LevelCountRow(MeasureLevelCode.IL3.getCode(), 5L)));
        when(dashboardMeasureQueryPort.findSnapshotModuleCounts(10L, currentYear)).thenReturn(List.of(
                new DashboardMeasureQueryPort.ModuleCountRow(101L, "Module A", 30L)));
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
        when(dashboardMeasureQueryPort.countMonthlySubmittedMeasures(10L, currentYear, now.getMonthValue())).thenReturn(18L);
        when(measureApprovalCountForApproverUseCase.myApprovalCount(10L, currentYear)).thenReturn(6L);

        List<DashboardMeasureQueryPort.MomHistoryEventRow> events = List.of(
                new DashboardMeasureQueryPort.MomHistoryEventRow(
                        1L, 10001L, ComMeasureChangeTypeCode.CREATE.getCode(), MeasureLevelCode.IL0.getCode(),
                        null, 101L, false, false, false, ComMeasureStatusCode.Ready.getCode(), now.minusHours(2)),
                new DashboardMeasureQueryPort.MomHistoryEventRow(
                        2L, 10001L, ComMeasureChangeTypeCode.MOVE_NODE.getCode(), MeasureLevelCode.IL2.getCode(),
                        101L, 202L, false, true, false, ComMeasureStatusCode.START.getCode(), now.minusHours(1)),
                new DashboardMeasureQueryPort.MomHistoryEventRow(
                        3L, 10001L, ComMeasureChangeTypeCode.CHANGE_LEVEL_STATUS.getCode(), MeasureLevelCode.IL1.getCode(),
                        null, null, true, false, false, ComMeasureStatusCode.START.getCode(), now.minusMinutes(30)),
                new DashboardMeasureQueryPort.MomHistoryEventRow(
                        4L, 10001L, ComMeasureChangeTypeCode.CHANGE_STATUS.getCode(), MeasureLevelCode.IL1.getCode(),
                        null, null, false, false, true, ComMeasureStatusCode.START.getCode(), now.minusMinutes(20))
        );
        when(dashboardMeasureQueryPort.findMomHistoryEvents(eq(10L), eq(currentYear), any(), any())).thenReturn(events);
        when(dashboardMeasureQueryPort.findModuleIdsByMeasureIds(anyList())).thenReturn(Map.of(10001L, 202L));

        DashboardMeasuresResponse response = dashboardMeasuresQueryService.getCommonMeasures(10L, currentYear, CurrencyCode.KRW);

        assertThat(response).isNotNull();
        assertThat(response.getTotalMeasures().getMomDelta()).isEqualTo(1L);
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
        assertThat(il1.getMomDelta()).isEqualTo(1L);
        assertThat(il2.getMomDelta()).isEqualTo(0L);

        DashboardMeasuresResponse.ModuleItem moduleA = response.getModuleDonut().getItems().stream()
                .filter(i -> Long.valueOf(101L).equals(i.getModuleId()))
                .findFirst()
                .orElseThrow();
        DashboardMeasuresResponse.ModuleItem moduleB = response.getModuleDonut().getItems().stream()
                .filter(i -> Long.valueOf(202L).equals(i.getModuleId()))
                .findFirst()
                .orElseThrow();
        assertThat(moduleA.getMomDelta()).isEqualTo(-1L);
        assertThat(moduleB.getModuleName()).isEqualTo("Module B");
        assertThat(moduleB.getCount()).isEqualTo(0L);
        assertThat(moduleB.getMomDelta()).isEqualTo(2L);

        verify(dashboardMeasureQueryPort).findMomHistoryEvents(eq(10L), eq(currentYear), any(), any());
        verify(dashboardMeasureQueryPort).countMonthlySubmittedMeasures(10L, currentYear, now.getMonthValue());
        verify(measureApprovalCountForApproverUseCase).myApprovalCount(10L, currentYear);
    }
}

