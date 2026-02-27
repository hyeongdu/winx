package com.lge.winx.biz.measure.submission.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.biz.measure.nodemeasure.api.dto.response.TaskExecutionItemResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.TaskExecutionQueryUseCase;
import com.lge.winx.biz.measure.submission.api.dto.response.ImplementationStatusResponse;
import com.lge.winx.biz.measure.submission.api.dto.response.PotentialStatusItemResponse;
import com.lge.winx.biz.measure.submission.application.port.PotentialStatusQueryUseCase;
import java.math.BigDecimal;
import java.util.List;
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

    @Test
    @DisplayName("measureId로 tasks와 potentials를 조합한 ImplementationStatusResponse를 반환한다")
    void getImplementationStatus_returnsCombinedResponse() {
        // given
        Long measureId = 1L;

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
                PotentialStatusItemResponse.builder().category("Plan").yearTotal(BigDecimal.valueOf(100)).build(),
                PotentialStatusItemResponse.builder().category("Act/FC").yearTotal(BigDecimal.valueOf(200)).build(),
                PotentialStatusItemResponse.builder().category("Previous Month").yearTotal(BigDecimal.valueOf(80))
                        .build(),
                PotentialStatusItemResponse.builder().category("vs Plan").yearTotal(BigDecimal.valueOf(100)).build(),
                PotentialStatusItemResponse.builder().category("vs PM").yearTotal(BigDecimal.valueOf(120)).build());

        when(taskExecutionQueryUseCase.getTasks(measureId)).thenReturn(mockTasks);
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
    @DisplayName("tasks가 비어 있어도 정상 응답을 반환한다")
    void getImplementationStatus_withEmptyTasks() {
        // given
        Long measureId = 2L;

        when(taskExecutionQueryUseCase.getTasks(measureId)).thenReturn(List.of());
        when(potentialStatusQueryUseCase.getPotentialStatus(measureId)).thenReturn(List.of());

        // when
        ImplementationStatusResponse response = service.getImplementationStatus(measureId);

        // then
        assertThat(response.getTasks()).isEmpty();
        assertThat(response.getPotentials()).isEmpty();
    }

    @Test
    @DisplayName("각 UseCase가 정확히 한 번씩 호출된다")
    void getImplementationStatus_callsEachUseCaseOnce() {
        // given
        Long measureId = 3L;

        when(taskExecutionQueryUseCase.getTasks(measureId)).thenReturn(List.of());
        when(potentialStatusQueryUseCase.getPotentialStatus(measureId)).thenReturn(List.of());

        // when
        service.getImplementationStatus(measureId);

        // then
        verify(taskExecutionQueryUseCase).getTasks(measureId);
        verify(potentialStatusQueryUseCase).getPotentialStatus(measureId);
    }
}
