package com.lge.winx.biz.measure.submission.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.biz.measure.nodemeasure.api.dto.response.TaskExecutionItemResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureSecurityContentAccessEnsureUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.TaskExecutionQueryUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmission;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureSubmissionQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.measure.submission.api.dto.response.ImplementationStatusResponse;
import com.lge.winx.biz.measure.submission.api.dto.response.PotentialStatusItemResponse;
import com.lge.winx.biz.measure.submission.application.port.PotentialStatusQueryUseCase;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MySubmissionImplementationStatusServiceTest {

    @InjectMocks
    private MySubmissionImplementationStatusService service;

    @Mock
    private TaskExecutionQueryUseCase taskExecutionQueryUseCase;

    @Mock
    private PotentialStatusQueryUseCase potentialStatusQueryUseCase;

    @Mock
    private NodeMeasureQueryPort nodeMeasureQueryPort;

    @Mock
    private MeasureSubmissionQueryPort measureSubmissionQueryPort;

    @Mock
    private MeasureSecurityContentAccessEnsureUseCase measureSecurityContentAccessEnsureUseCase;

    private void stubMeasure(Long measureId) {
        NodeMeasure m = new NodeMeasure();
        m.setId(measureId);
        m.setNodeBusinessId(10L);
        when(nodeMeasureQueryPort.findById(measureId)).thenReturn(Optional.of(m));
        doNothing()
                .when(measureSecurityContentAccessEnsureUseCase)
                .ensureCurrentUserMayViewMeasureData(anyLong(), anyLong());
    }

    @Test
    @DisplayName("measureId로 tasks와 potentials를 조합한 ImplementationStatusResponse를 반환한다")
    void getImplementationStatus_returnsCombinedResponse() {
        // given
        Long measureId = 1L;
        stubMeasure(measureId);

        List<TaskExecutionItemResponse> mockTasks = List.of(
                TaskExecutionItemResponse.builder()
                        .id(10L)
                        .trackingId(1)
                        .action("Action A")
                        .build(),
                TaskExecutionItemResponse.builder()
                        .id(20L)
                        .trackingId(2)
                        .action("Action B")
                        .build());

        List<PotentialStatusItemResponse> mockPotentials = List.of(
                PotentialStatusItemResponse.builder().category("Plan").details(List.of()).build(),
                PotentialStatusItemResponse.builder().category("Act/FC").details(List.of()).build(),
                PotentialStatusItemResponse.builder().category("Previous Month").details(List.of()).build(),
                PotentialStatusItemResponse.builder().category("vs Plan").details(List.of()).build(),
                PotentialStatusItemResponse.builder().category("vs PM").details(List.of()).build());

        when(measureSubmissionQueryPort.findByNodeMeasureIdAndYearAndMonth(eq(measureId), any(), any()))
                .thenReturn(Optional.empty());
        when(taskExecutionQueryUseCase.getTasks(measureId).getTasks()).thenReturn(mockTasks);
        when(potentialStatusQueryUseCase.getPotentialStatus(measureId)).thenReturn(mockPotentials);

        // when
        ImplementationStatusResponse response = service.getImplementationStatus(measureId);

        // then
        assertThat(response).isNotNull();

        // tasks 검증
        assertThat(response.getTasks()).hasSize(2);
        assertThat(response.getTasks().get(0).getId()).isEqualTo(10L);
        assertThat(response.getTasks().get(1).getId()).isEqualTo(20L);

        // potentials 검증 (5개 category 순서)
        assertThat(response.getPotentials()).hasSize(5);
        assertThat(response.getPotentials().get(0).getCategory()).isEqualTo("Plan");
        assertThat(response.getPotentials().get(1).getCategory()).isEqualTo("Act/FC");
        assertThat(response.getPotentials().get(2).getCategory()).isEqualTo("Previous Month");
        assertThat(response.getPotentials().get(3).getCategory()).isEqualTo("vs Plan");
        assertThat(response.getPotentials().get(4).getCategory()).isEqualTo("vs PM");
    }

    @Test
    @DisplayName("이번 달 제출 이력이 있으면 comment를 응답에 포함한다")
    void getImplementationStatus_withComment() {
        // given
        Long measureId = 1L;
        stubMeasure(measureId);
        String expectedComment = "이번 달 실적 반영 완료";

        MeasureSubmission submission = new MeasureSubmission();
        submission.setComment(expectedComment);

        when(measureSubmissionQueryPort.findByNodeMeasureIdAndYearAndMonth(eq(measureId), any(), any()))
                .thenReturn(Optional.of(submission));
        when(taskExecutionQueryUseCase.getTasks(measureId).getTasks()).thenReturn(List.of());
        when(potentialStatusQueryUseCase.getPotentialStatus(measureId)).thenReturn(List.of());

        // when
        ImplementationStatusResponse response = service.getImplementationStatus(measureId);

        // then
        assertThat(response.getComment()).isEqualTo(expectedComment);
    }

    @Test
    @DisplayName("이번 달 제출 이력이 없으면 comment는 null이다")
    void getImplementationStatus_withoutComment() {
        // given
        Long measureId = 2L;
        stubMeasure(measureId);

        when(measureSubmissionQueryPort.findByNodeMeasureIdAndYearAndMonth(eq(measureId), any(), any()))
                .thenReturn(Optional.empty());
        when(taskExecutionQueryUseCase.getTasks(measureId).getTasks()).thenReturn(List.of());
        when(potentialStatusQueryUseCase.getPotentialStatus(measureId)).thenReturn(List.of());

        // when
        ImplementationStatusResponse response = service.getImplementationStatus(measureId);

        // then
        assertThat(response.getComment()).isNull();
    }

    @Test
    @DisplayName("tasks가 비어 있어도 정상 응답을 반환한다")
    void getImplementationStatus_withEmptyTasks() {
        // given
        Long measureId = 2L;
        stubMeasure(measureId);

        when(measureSubmissionQueryPort.findByNodeMeasureIdAndYearAndMonth(eq(measureId), any(), any()))
                .thenReturn(Optional.empty());
        when(taskExecutionQueryUseCase.getTasks(measureId).getTasks()).thenReturn(List.of());
        when(potentialStatusQueryUseCase.getPotentialStatus(measureId)).thenReturn(List.of());

        // when
        ImplementationStatusResponse response = service.getImplementationStatus(measureId);

        // then
        assertThat(response.getTasks()).isEmpty();
        assertThat(response.getPotentials()).isEmpty();
    }

    @Test
    @DisplayName("각 UseCase와 Port가 정확히 한 번씩 호출된다")
    void getImplementationStatus_callsEachUseCaseOnce() {
        // given
        Long measureId = 3L;
        stubMeasure(measureId);

        when(measureSubmissionQueryPort.findByNodeMeasureIdAndYearAndMonth(eq(measureId), any(), any()))
                .thenReturn(Optional.empty());
        when(taskExecutionQueryUseCase.getTasks(measureId).getTasks()).thenReturn(List.of());
        when(potentialStatusQueryUseCase.getPotentialStatus(measureId)).thenReturn(List.of());

        // when
        service.getImplementationStatus(measureId);

        // then
        verify(taskExecutionQueryUseCase).getTasks(measureId);
        verify(potentialStatusQueryUseCase).getPotentialStatus(measureId);
        verify(measureSubmissionQueryPort).findByNodeMeasureIdAndYearAndMonth(eq(measureId), any(), any());
        verify(measureSecurityContentAccessEnsureUseCase).ensureCurrentUserMayViewMeasureData(10L, measureId);
    }
}
