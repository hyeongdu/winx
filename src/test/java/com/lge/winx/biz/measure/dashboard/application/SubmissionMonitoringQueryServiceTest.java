package com.lge.winx.biz.measure.dashboard.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionMonitoringModuleSummaryResponse;
import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionMonitoringSubmissionExcelResponse;
import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionMonitoringSubmissionRequest;
import com.lge.winx.biz.measure.dashboard.persistence.port.SubmissionMonitoringQueryPort;
import com.lge.winx.biz.measure.submission.application.port.SubmissionEffectiveDeadlineQueryUseCase;
import com.lge.winx.biz.measure.submission.application.port.SubmissionEffectiveDeadlineResult;
import com.lge.winx.biz.syslog.application.port.SubmissionMonitoringExcelDownloadSystemLogUseCase;
import com.lge.winx.common.api.dto.ComCodeResponse;
import com.lge.winx.common.application.port.ComCodeQueryUseCase;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

@ExtendWith(MockitoExtension.class)
class SubmissionMonitoringQueryServiceTest {

    @Mock
    private SubmissionMonitoringQueryPort submissionMonitoringQueryPort;

    @Mock
    private SubmissionMonitoringExcelDownloadSystemLogUseCase submissionMonitoringExcelDownloadSystemLogUseCase;

    @Mock
    private SubmissionEffectiveDeadlineQueryUseCase submissionEffectiveDeadlineQueryUseCase;

    @Mock
    private UserQueryPort userQueryPort;

    @Mock
    private UserExistenceUseCase userExistenceUseCase;

    @Mock
    private ComCodeQueryUseCase comCodeQueryUseCase;

    @InjectMocks
    private SubmissionMonitoringQueryService submissionMonitoringQueryService;

    @Test
    @DisplayName("Module Summary 조회 시 제출률 기준으로 모듈 요약을 응답한다")
    void getModuleSummary_returnsModuleSummarySortedBySubmissionRate() {
        // Given
        when(submissionMonitoringQueryPort.findActiveModules(10L)).thenReturn(List.of(
                new SubmissionMonitoringQueryPort.ActiveModuleRow(101L, "Module A"),
                new SubmissionMonitoringQueryPort.ActiveModuleRow(202L, "Module B"),
                new SubmissionMonitoringQueryPort.ActiveModuleRow(303L, "Module C")));
        when(submissionMonitoringQueryPort.findModuleRequiredCounts(10L)).thenReturn(List.of(
                new SubmissionMonitoringQueryPort.ModuleRequiredCountRow(101L, "Module A", 4L),
                new SubmissionMonitoringQueryPort.ModuleRequiredCountRow(202L, "Module B", 2L),
                new SubmissionMonitoringQueryPort.ModuleRequiredCountRow(303L, "Module C", 3L)));
        when(submissionMonitoringQueryPort.findModuleSubmittedCounts(eq(10L), any(Integer.class), any(Integer.class))).thenReturn(List.of(
                new SubmissionMonitoringQueryPort.ModuleSubmittedCountRow(101L, 2L),
                new SubmissionMonitoringQueryPort.ModuleSubmittedCountRow(202L, 2L),
                new SubmissionMonitoringQueryPort.ModuleSubmittedCountRow(303L, 0L)));

        // When
        SubmissionMonitoringModuleSummaryResponse response = submissionMonitoringQueryService.getModuleSummary(10L);

        // Then
        assertThat(response.getModules()).hasSize(3);
        assertThat(response.getModules().get(0).getModuleId()).isEqualTo(202L);
        assertThat(response.getModules().get(0).getSubmissionRate()).isEqualByComparingTo("100.0");
        assertThat(response.getModules().get(1).getModuleId()).isEqualTo(101L);
        assertThat(response.getModules().get(1).getSubmissionRate()).isEqualByComparingTo("50.0");
        assertThat(response.getModules().get(2).getModuleId()).isEqualTo(303L);
        assertThat(response.getTotal().getModuleCount()).isEqualTo(3);
        assertThat(response.getTotal().getRequiredSubmissionCount()).isEqualTo(9L);
        assertThat(response.getTotal().getSubmittedCount()).isEqualTo(4L);
        assertThat(response.getTotal().getSubmissionRate()).isEqualByComparingTo(new BigDecimal("44.4"));
    }

    @Test
    @DisplayName("Submission Excel 조회 시 정렬과 전체 건수, 메일 발송 가능 여부를 응답한다")
    void getSubmissionsExcel_returnsSortedItemsAndMailReminderAvailability() {
        // Given
        SubmissionMonitoringSubmissionRequest request = new SubmissionMonitoringSubmissionRequest();
        request.setBusinessId(10L);
        request.setKeyword("  alpha  ");

        Sort sort = Sort.by(
                Sort.Order.desc("moduleName"),
                Sort.Order.asc("trackingId"));
        when(submissionEffectiveDeadlineQueryUseCase.getEffectiveDeadline(10L))
                .thenReturn(new SubmissionEffectiveDeadlineResult(LocalDateTime.of(2026, 3, 25, 18, 0), true));
        when(userQueryPort.findIdsByNameContaining("alpha")).thenReturn(List.of(7L, 8L));
        when(comCodeQueryUseCase.getPositions("ko")).thenReturn(List.of(
                new ComCodeResponse("P001", "책임"),
                new ComCodeResponse("P002", "수석")));
        when(userExistenceUseCase.findAllById(List.of(7L, 8L)))
                .thenReturn(List.of(user(7L, "Alice", "P001"), user(8L, "Bob", "P002")));
        when(submissionMonitoringQueryPort.findSubmissionList(
                any(SubmissionMonitoringQueryPort.SubmissionSearchQuery.class),
                any(Integer.class),
                any(Integer.class),
                eq(sort),
                any(String.class)))
                .thenReturn(List.of(
                        new SubmissionMonitoringQueryPort.SubmissionRow(
                                1L,
                                "M0002",
                                "Module Z",
                                "Workstream A",
                                "Measure B",
                                "Dept A",
                                7L,
                                "Alice",
                                "02",
                                LocalDateTime.of(2026, 3, 1, 9, 0),
                                true,
                                LocalDateTime.of(2026, 3, 10, 10, 0),
                                LocalDateTime.of(2026, 3, 10, 10, 0),
                                "submitted",
                                LocalDateTime.of(2026, 3, 11, 9, 0),
                                LocalDateTime.of(2026, 3, 12, 9, 0),
                                true,
                                Boolean.FALSE),
                        new SubmissionMonitoringQueryPort.SubmissionRow(
                                2L,
                                "M0001",
                                "Module A",
                                "Workstream B",
                                "Measure A",
                                "Dept B",
                                8L,
                                "Bob",
                                "03",
                                LocalDateTime.of(2026, 3, 2, 9, 0),
                                false,
                                null,
                                null,
                                null,
                                null,
                                null,
                                false,
                                Boolean.TRUE)));

        // When
        SubmissionMonitoringSubmissionExcelResponse response =
                submissionMonitoringQueryService.getSubmissionsExcel(request, PageRequest.of(0, 20, sort), "ko");

        // Then
        assertThat(response.getTotalElements()).isEqualTo(2L);
        assertThat(response.getItems()).hasSize(2);
        assertThat(response.getItems().get(0).getTrackingId()).isEqualTo("M0002");
        assertThat(response.getItems().get(0).getMeasureOwnerPositionName()).isEqualTo("책임");
        assertThat(response.getItems().get(0).getSubmission().getStatus().getCode()).isEqualTo("SUBMITTED");
        assertThat(response.getItems().get(1).getTrackingId()).isEqualTo("M0001");
        assertThat(response.getItems().get(1).getMeasureOwnerPositionName()).isEqualTo("수석");
        assertThat(response.getItems().get(1).getSubmission().getStatus().getCode()).isEqualTo("NOT_SUBMITTED");
        assertThat(response.getScope().getKeyword()).isEqualTo("alpha");
        assertThat(response.getScope().isMailReminderAvailable()).isTrue();

        verify(submissionMonitoringQueryPort).findSubmissionList(
                any(SubmissionMonitoringQueryPort.SubmissionSearchQuery.class),
                any(Integer.class),
                any(Integer.class),
                eq(sort),
                any(String.class));
        verify(submissionMonitoringExcelDownloadSystemLogUseCase).save(10L);
    }

    private User user(Long id, String name, String positionCode) {
        User user = new User();
        user.setId(id);
        user.setName(name);
        user.setPositionCode(positionCode);
        return user;
    }
}
