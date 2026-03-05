package com.lge.winx.biz.measure.nodemeasure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.lge.winx.biz.measure.measureLog.application.dto.SaveTaskHistoryRequest;
import com.lge.winx.biz.measure.measureLog.application.port.TaskHistoryLogSaveUseCase;
import com.lge.winx.biz.measure.nodemeasure.api.dto.TaskPlanItemRequest;
import com.lge.winx.biz.measure.nodemeasure.application.TaskPlanDateUpdateService;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TaskPlanDateUpdateServiceTest {

    @Mock
    private MeasureTaskQueryPort measureTaskQueryPort;
    @Mock
    private MeasureTaskCommandPort measureTaskCommandPort;
    @Mock
    private NodeMeasureQueryPort nodeMeasureQueryPort;
    @Mock
    private TaskHistoryLogSaveUseCase taskHistoryLogSaveUseCase;

    @InjectMocks
    private TaskPlanDateUpdateService service;

    private MockedStatic<ContextInfoUtil> ctxMock;

    private static final Long MEASURE_ID = 1L;
    private static final String USER_ID = "test-user";

    @BeforeEach
    void setUp() {
        ctxMock = mockStatic(ContextInfoUtil.class);
        ctxMock.when(ContextInfoUtil::getContextMemberNoToString).thenReturn(USER_ID);
    }

    @AfterEach
    void tearDown() {
        ctxMock.close();
    }

    // ── 공통 픽스처 ─────────────────────────────────────────────────────────

    private NodeMeasure il2Measure() {
        NodeMeasure m = new NodeMeasure();
        m.setId(MEASURE_ID);
        m.setMeasureLevelCode(MeasureLevelCode.IL2.getCode());
        return m;
    }

    private MeasureTask existingTask(Integer trackingId, LocalDate planStart, LocalDate planEnd) {
        MeasureTask t = new MeasureTask();
        t.setId(100L);
        t.setNodeMeasureId(MEASURE_ID);
        t.setTrackingId(trackingId);
        t.setPlanStartDate(planStart);
        t.setPlanEndDate(planEnd);
        t.setAction("기존 Action");
        t.setTaskStatusCode("01");
        t.setIsActive(true);
        return t;
    }

    private TaskPlanItemRequest itemRequest(Integer trackingId, LocalDate start, LocalDate end) {
        TaskPlanItemRequest req = new TaskPlanItemRequest();
        req.setTrackingId(trackingId);
        req.setStartDate(start);
        req.setEndDate(end);
        req.setName("Task Action");
        return req;
    }

    // ── 테스트 케이스 ─────────────────────────────────────────────────────────

    @Test
    @DisplayName("Task가 없으면 신규 MeasureTask를 INSERT한다")
    void updateTaskPlanDate_taskNotFound_insertsNewTask() {
        // given
        given(nodeMeasureQueryPort.findById(MEASURE_ID)).willReturn(Optional.of(il2Measure()));
        given(measureTaskQueryPort.findActiveByNodeMeasureIdAndTrackingId(eq(MEASURE_ID), eq(1)))
                .willReturn(Optional.empty());

        TaskPlanItemRequest item = itemRequest(1, LocalDate.of(2025, 3, 1), LocalDate.of(2025, 5, 31));

        // when
        service.updateTaskPlanDate(MEASURE_ID, List.of(item));

        // then
        ArgumentCaptor<MeasureTask> captor = ArgumentCaptor.forClass(MeasureTask.class);
        verify(measureTaskCommandPort).save(captor.capture());
        MeasureTask saved = captor.getValue();

        assertThat(saved.getId()).isNull(); // 신규 → id 없음
        assertThat(saved.getNodeMeasureId()).isEqualTo(MEASURE_ID);
        assertThat(saved.getTrackingId()).isEqualTo(1);
        assertThat(saved.getPlanStartDate()).isEqualTo(LocalDate.of(2025, 3, 1));
        assertThat(saved.getPlanEndDate()).isEqualTo(LocalDate.of(2025, 5, 31));
        assertThat(saved.getIsActive()).isTrue();
        assertThat(saved.getRegId()).isEqualTo(USER_ID);

        // 신규 등록이므로 이력 로그 미호출
        verify(taskHistoryLogSaveUseCase, never()).saveTaskHistoryAndLog(any(), any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("planStart, planEnd가 모두 동일하면 저장 없이 스킵한다")
    void updateTaskPlanDate_datesUnchanged_skips() {
        // given
        LocalDate start = LocalDate.of(2025, 1, 1);
        LocalDate end = LocalDate.of(2025, 3, 31);

        given(nodeMeasureQueryPort.findById(MEASURE_ID)).willReturn(Optional.of(il2Measure()));
        given(measureTaskQueryPort.findActiveByNodeMeasureIdAndTrackingId(eq(MEASURE_ID), eq(1)))
                .willReturn(Optional.of(existingTask(1, start, end)));

        TaskPlanItemRequest item = itemRequest(1, start, end); // 동일 날짜

        // when
        service.updateTaskPlanDate(MEASURE_ID, List.of(item));

        // then
        verify(measureTaskCommandPort, never()).save(any());
        verify(taskHistoryLogSaveUseCase, never()).saveTaskHistoryAndLog(any(), any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("planEnd가 변경되면 이력 로그를 저장하고 Task를 UPDATE한다")
    void updateTaskPlanDate_endDateChanged_updatesAndLogs() {
        // given
        LocalDate originalStart = LocalDate.of(2025, 1, 1);
        LocalDate originalEnd = LocalDate.of(2025, 3, 31);
        LocalDate newEnd = LocalDate.of(2025, 4, 30);

        given(nodeMeasureQueryPort.findById(MEASURE_ID)).willReturn(Optional.of(il2Measure()));
        given(measureTaskQueryPort.findActiveByNodeMeasureIdAndTrackingId(eq(MEASURE_ID), eq(1)))
                .willReturn(Optional.of(existingTask(1, originalStart, originalEnd)));

        TaskPlanItemRequest item = itemRequest(1, originalStart, newEnd);

        // when
        service.updateTaskPlanDate(MEASURE_ID, List.of(item));

        // then - 이력 로그 호출
        verify(taskHistoryLogSaveUseCase).saveTaskHistoryAndLog(
                any(MeasureTask.class),
                any(SaveTaskHistoryRequest.class),
                any(NodeMeasure.class),
                eq(null),
                eq(USER_ID),
                any());

        // then - Task 저장 내용 검증
        ArgumentCaptor<MeasureTask> captor = ArgumentCaptor.forClass(MeasureTask.class);
        verify(measureTaskCommandPort).save(captor.capture());
        MeasureTask saved = captor.getValue();
        assertThat(saved.getPlanStartDate()).isEqualTo(originalStart);
        assertThat(saved.getPlanEndDate()).isEqualTo(newEnd);
        assertThat(saved.getUpdId()).isEqualTo(USER_ID);
    }

    @Test
    @DisplayName("planStart가 변경되면 이력 로그를 저장하고 Task를 UPDATE한다")
    void updateTaskPlanDate_startDateChanged_updatesAndLogs() {
        // given
        LocalDate originalStart = LocalDate.of(2025, 1, 1);
        LocalDate originalEnd = LocalDate.of(2025, 3, 31);
        LocalDate newStart = LocalDate.of(2025, 2, 1);

        given(nodeMeasureQueryPort.findById(MEASURE_ID)).willReturn(Optional.of(il2Measure()));
        given(measureTaskQueryPort.findActiveByNodeMeasureIdAndTrackingId(eq(MEASURE_ID), eq(1)))
                .willReturn(Optional.of(existingTask(1, originalStart, originalEnd)));

        TaskPlanItemRequest item = itemRequest(1, newStart, originalEnd);

        // when
        service.updateTaskPlanDate(MEASURE_ID, List.of(item));

        // then
        verify(taskHistoryLogSaveUseCase).saveTaskHistoryAndLog(any(), any(), any(), any(), any(), any());
        ArgumentCaptor<MeasureTask> captor = ArgumentCaptor.forClass(MeasureTask.class);
        verify(measureTaskCommandPort).save(captor.capture());
        assertThat(captor.getValue().getPlanStartDate()).isEqualTo(newStart);
    }

    @Test
    @DisplayName("여러 항목 혼합 - INSERT / 스킵 / UPDATE 각각 처리된다")
    void updateTaskPlanDate_mixedList() {
        // given
        LocalDate start = LocalDate.of(2025, 1, 1);
        LocalDate end = LocalDate.of(2025, 3, 31);
        LocalDate newEnd = LocalDate.of(2025, 4, 30);

        given(nodeMeasureQueryPort.findById(MEASURE_ID)).willReturn(Optional.of(il2Measure()));

        // 항목1: 없음 → INSERT
        given(measureTaskQueryPort.findActiveByNodeMeasureIdAndTrackingId(eq(MEASURE_ID), eq(1)))
                .willReturn(Optional.empty());
        // 항목2: 같음 → 스킵
        given(measureTaskQueryPort.findActiveByNodeMeasureIdAndTrackingId(eq(MEASURE_ID), eq(2)))
                .willReturn(Optional.of(existingTask(2, start, end)));
        // 항목3: 다름 → UPDATE
        given(measureTaskQueryPort.findActiveByNodeMeasureIdAndTrackingId(eq(MEASURE_ID), eq(3)))
                .willReturn(Optional.of(existingTask(3, start, end)));

        List<TaskPlanItemRequest> items = List.of(
                itemRequest(1, start, end), // INSERT
                itemRequest(2, start, end), // 스킵 (동일)
                itemRequest(3, start, newEnd) // UPDATE
        );

        // when
        service.updateTaskPlanDate(MEASURE_ID, items);

        // then - save 2번 (INSERT 1 + UPDATE 1)
        verify(measureTaskCommandPort, times(2)).save(any(MeasureTask.class));
        // then - 이력 로그 1번 (UPDATE만)
        verify(taskHistoryLogSaveUseCase, times(1)).saveTaskHistoryAndLog(any(), any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("Measure가 존재하지 않으면 예외가 발생한다")
    void updateTaskPlanDate_measureNotFound_throwsException() {
        given(nodeMeasureQueryPort.findById(MEASURE_ID)).willReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateTaskPlanDate(MEASURE_ID, List.of()))
                .isInstanceOf(CustomApiException.class);
    }

    @Test
    @DisplayName("Measure가 IL2가 아니면 예외가 발생한다")
    void updateTaskPlanDate_notIL2_throwsException() {
        NodeMeasure measure = new NodeMeasure();
        measure.setId(MEASURE_ID);
        measure.setMeasureLevelCode(MeasureLevelCode.IL1.getCode()); // IL2 아님

        given(nodeMeasureQueryPort.findById(MEASURE_ID)).willReturn(Optional.of(measure));

        assertThatThrownBy(() -> service.updateTaskPlanDate(MEASURE_ID, List.of()))
                .isInstanceOf(CustomApiException.class);
    }

    @Test
    @DisplayName("taskPlanList가 비어있으면 아무것도 처리하지 않는다")
    void updateTaskPlanDate_emptyList_doesNothing() {
        given(nodeMeasureQueryPort.findById(MEASURE_ID)).willReturn(Optional.of(il2Measure()));

        service.updateTaskPlanDate(MEASURE_ID, List.of());

        verify(measureTaskCommandPort, never()).save(any());
        verify(taskHistoryLogSaveUseCase, never()).saveTaskHistoryAndLog(any(), any(), any(), any(), any(), any());
    }
}
