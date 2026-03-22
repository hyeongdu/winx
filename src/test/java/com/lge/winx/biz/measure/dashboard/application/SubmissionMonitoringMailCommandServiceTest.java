package com.lge.winx.biz.measure.dashboard.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionMonitoringMailReminderRequest;
import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionMonitoringMailReminderResponse;
import com.lge.winx.biz.measure.dashboard.persistence.port.SubmissionMonitoringMailTargetQueryPort;
import com.lge.winx.biz.measure.submission.application.port.SubmissionEffectiveDeadlineQueryUseCase;
import com.lge.winx.biz.measure.submission.application.port.SubmissionEffectiveDeadlineResult;
import com.lge.winx.biz.syslog.application.port.SubmissionMonitoringUpdateSystemLogUseCase;
import com.lge.winx.mail.application.port.SendTemplateMailUseCase;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SubmissionMonitoringMailCommandServiceTest {

    @Mock
    private SubmissionMonitoringMailTargetQueryPort submissionMonitoringMailTargetQueryPort;

    @Mock
    private SendTemplateMailUseCase sendTemplateMailUseCase;

    @Mock
    private SubmissionMonitoringUpdateSystemLogUseCase submissionMonitoringUpdateSystemLogUseCase;

    @Mock
    private SubmissionEffectiveDeadlineQueryUseCase submissionEffectiveDeadlineQueryUseCase;

    @InjectMocks
    private SubmissionMonitoringMailCommandService submissionMonitoringMailCommandService;

    @Test
    @DisplayName("메일 발송 실패 시 제외 목록에 포함하고 성공 건수에서 제외한다")
    void sendMailReminders_whenMailSendFails_excludesMeasureAndCountsZeroSentMail() {
        // Given
        SubmissionMonitoringMailReminderRequest request = createRequest(List.of(11L));
        when(submissionEffectiveDeadlineQueryUseCase.getEffectiveDeadline(10L))
                .thenReturn(new SubmissionEffectiveDeadlineResult(LocalDateTime.of(2026, 3, 25, 18, 0), true));
        when(submissionMonitoringMailTargetQueryPort.findMailTargets(eq(10L), eq(List.of(11L)), any(Integer.class), any(Integer.class)))
                .thenReturn(List.of(new SubmissionMonitoringMailTargetQueryPort.SubmissionMonitoringMailTargetRow(
                        11L,
                        "M0011",
                        true,
                        101L,
                        "owner@lge.com",
                        "pmo@lge.com",
                        "leader@lge.com",
                        "controller@lge.com",
                        false)));
        when(sendTemplateMailUseCase.send(org.mockito.ArgumentMatchers.<List<String>>any(), any(), eq("제출 독촉"), any(), any()))
                .thenReturn(false);

        // When
        SubmissionMonitoringMailReminderResponse response =
                submissionMonitoringMailCommandService.sendMailReminders(request);

        // Then
        assertThat(response.getEligibleMeasureCount()).isEqualTo(1);
        assertThat(response.getSentMailCount()).isEqualTo(0);
        assertThat(response.getExcludedMeasureCount()).isEqualTo(1);
        assertThat(response.getExcludedMeasures().get(0).getNodeMeasureId()).isEqualTo(11L);
        assertThat(response.getExcludedMeasures().get(0).getReasonCode()).isEqualTo("MAIL_SEND_FAILED");
        verify(submissionMonitoringUpdateSystemLogUseCase).save(10L, 0);
    }

    @Test
    @DisplayName("이미 제출된 Measure는 메일 발송 대상에서 제외한다")
    void sendMailReminders_whenMeasureAlreadySubmitted_excludesSubmittedMeasure() {
        // Given
        SubmissionMonitoringMailReminderRequest request = createRequest(List.of(21L));
        when(submissionEffectiveDeadlineQueryUseCase.getEffectiveDeadline(10L))
                .thenReturn(new SubmissionEffectiveDeadlineResult(LocalDateTime.of(2026, 3, 25, 18, 0), true));
        when(submissionMonitoringMailTargetQueryPort.findMailTargets(eq(10L), eq(List.of(21L)), any(Integer.class), any(Integer.class)))
                .thenReturn(List.of(new SubmissionMonitoringMailTargetQueryPort.SubmissionMonitoringMailTargetRow(
                        21L,
                        "M0021",
                        true,
                        201L,
                        "owner@lge.com",
                        null,
                        null,
                        null,
                        true)));

        // When
        SubmissionMonitoringMailReminderResponse response =
                submissionMonitoringMailCommandService.sendMailReminders(request);

        // Then
        assertThat(response.getEligibleMeasureCount()).isEqualTo(0);
        assertThat(response.getSentMailCount()).isEqualTo(0);
        assertThat(response.getExcludedMeasureCount()).isEqualTo(1);
        assertThat(response.getExcludedMeasures().get(0).getReasonCode()).isEqualTo("SUBMITTED_ALREADY");
        verify(sendTemplateMailUseCase, never())
                .send(org.mockito.ArgumentMatchers.<List<String>>any(), any(), any(String.class), any(), any());
        verify(submissionMonitoringUpdateSystemLogUseCase).save(10L, 0);
    }

    @Test
    @DisplayName("Owner email이 없는 Measure는 메일 발송 대상에서 제외한다")
    void sendMailReminders_whenOwnerEmailMissing_excludesMeasureWithoutOwnerEmail() {
        // Given
        SubmissionMonitoringMailReminderRequest request = createRequest(List.of(31L));
        when(submissionEffectiveDeadlineQueryUseCase.getEffectiveDeadline(10L))
                .thenReturn(new SubmissionEffectiveDeadlineResult(LocalDateTime.of(2026, 3, 25, 18, 0), true));
        when(submissionMonitoringMailTargetQueryPort.findMailTargets(eq(10L), eq(List.of(31L)), any(Integer.class), any(Integer.class)))
                .thenReturn(List.of(new SubmissionMonitoringMailTargetQueryPort.SubmissionMonitoringMailTargetRow(
                        31L,
                        "M0031",
                        true,
                        301L,
                        "   ",
                        "pmo@lge.com",
                        null,
                        null,
                        false)));

        // When
        SubmissionMonitoringMailReminderResponse response =
                submissionMonitoringMailCommandService.sendMailReminders(request);

        // Then
        assertThat(response.getEligibleMeasureCount()).isEqualTo(0);
        assertThat(response.getSentMailCount()).isEqualTo(0);
        assertThat(response.getExcludedMeasureCount()).isEqualTo(1);
        assertThat(response.getExcludedMeasures().get(0).getReasonCode()).isEqualTo("OWNER_EMAIL_NOT_FOUND");
        verify(sendTemplateMailUseCase, never())
                .send(org.mockito.ArgumentMatchers.<List<String>>any(), any(), any(String.class), any(), any());
        verify(submissionMonitoringUpdateSystemLogUseCase).save(10L, 0);
    }

    @Test
    @DisplayName("메일 독촉 가능 시점이 아니면 메일 발송을 차단한다")
    void sendMailReminders_whenMailReminderUnavailable_throwsDeadlineExceeded() {
        // Given
        SubmissionMonitoringMailReminderRequest request = createRequest(List.of(41L));
        when(submissionEffectiveDeadlineQueryUseCase.getEffectiveDeadline(10L))
                .thenReturn(new SubmissionEffectiveDeadlineResult(LocalDateTime.of(2026, 3, 25, 18, 0), false));

        // When
        CustomApiException exception = assertThrows(CustomApiException.class,
                () -> submissionMonitoringMailCommandService.sendMailReminders(request));

        // Then
        assertThat(exception.getErrorCode()).isEqualTo(BaseErrorCode.SUBMISSION_DEADLINE_EXCEEDED);
        verify(submissionMonitoringMailTargetQueryPort, never())
                .findMailTargets(any(), any(), any(Integer.class), any(Integer.class));
        verify(submissionMonitoringUpdateSystemLogUseCase, never()).save(any(), any(Integer.class));
    }

    private SubmissionMonitoringMailReminderRequest createRequest(List<Long> nodeMeasureIds) {
        SubmissionMonitoringMailReminderRequest request = new SubmissionMonitoringMailReminderRequest();
        request.setBusinessId(10L);
        request.setNodeMeasureIds(nodeMeasureIds);
        request.setSubject("제출 독촉");
        request.setContent("내용");
        return request;
    }
}
