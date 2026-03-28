package com.lge.winx.biz.measure.nodemeasure;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.lge.winx.biz.measure.nodemeasure.application.TaskPlanDateUpdateService;
import com.lge.winx.biz.measure.nodemeasure.application.component.NodeMeasureTaskHistoryRecorder;
import com.lge.winx.biz.measure.nodemeasure.application.component.NodeMeasureTaskSnapshotUpdater;
import com.lge.winx.biz.measure.nodemeasure.application.dto.TaskPlanDateChangeDto;
import com.lge.winx.biz.measure.nodemeasure.application.dto.TaskPlanDateSnapshot;
import com.lge.winx.biz.measure.nodemeasure.application.dto.TaskUpdateSnapshotResult;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TaskPlanDateUpdateServiceTest {

    @Mock
    private NodeMeasureQueryPort nodeMeasureQueryPort;
    @Mock
    private NodeMeasureTaskSnapshotUpdater taskSnapshotUpdater;
    @Mock
    private NodeMeasureTaskHistoryRecorder taskHistoryRecorder;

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

    // ── 공통 픽스처 ──────────────────────────────────────────────────────────

    private NodeMeasure il2Measure() {
        NodeMeasure m = new NodeMeasure();
        m.setId(MEASURE_ID);
        m.setMeasureLevelCode(MeasureLevelCode.IL2.getCode());
        return m;
    }

    private TaskPlanDateChangeDto changeDto(Integer trackingId, LocalDate start, LocalDate end) {
        TaskPlanDateSnapshot current = new TaskPlanDateSnapshot();
        current.setTrackingId(trackingId);
        current.setStartDate(start);
        current.setEndDate(end);
        current.setAction("Task Action");

        TaskPlanDateChangeDto dto = new TaskPlanDateChangeDto();
        dto.setCurrent(current);
        return dto;
    }

    private TaskUpdateSnapshotResult emptySnapshot() {
        return TaskUpdateSnapshotResult.builder()
                .measureId(MEASURE_ID)
                .oldTaskByTrackingId(Map.of())
                .newTaskByTrackingId(Map.of())
                .build();
    }

    // ── 테스트 케이스 ─────────────────────────────────────────────────────────

    @Test
    @DisplayName("changes가 null이면 updater/recorder를 호출하지 않는다")
    void updateTaskPlanDate_nullChanges_doesNothing() {
        given(nodeMeasureQueryPort.findById(MEASURE_ID)).willReturn(Optional.of(il2Measure()));

        service.updateTaskPlanDate(MEASURE_ID, null);

        verify(taskSnapshotUpdater, never()).updateTask(any(), any(), any(), any());
        verify(taskHistoryRecorder, never()).recordHistory(any(), any(), any(), any());
    }

    @Test
    @DisplayName("changes가 비어있으면 updater/recorder를 호출하지 않는다")
    void updateTaskPlanDate_emptyChanges_doesNothing() {
        given(nodeMeasureQueryPort.findById(MEASURE_ID)).willReturn(Optional.of(il2Measure()));

        service.updateTaskPlanDate(MEASURE_ID, Map.of());

        verify(taskSnapshotUpdater, never()).updateTask(any(), any(), any(), any());
        verify(taskHistoryRecorder, never()).recordHistory(any(), any(), any(), any());
    }

    @Test
    @DisplayName("Measure가 존재하지 않으면 예외가 발생한다")
    void updateTaskPlanDate_measureNotFound_throwsException() {
        given(nodeMeasureQueryPort.findById(MEASURE_ID)).willReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateTaskPlanDate(MEASURE_ID, Map.of()))
                .isInstanceOf(CustomApiException.class);
    }

    @Test
    @DisplayName("Measure가 IL2가 아니면 예외가 발생한다")
    void updateTaskPlanDate_notIL2_throwsException() {
        NodeMeasure measure = new NodeMeasure();
        measure.setId(MEASURE_ID);
        measure.setMeasureLevelCode(MeasureLevelCode.IL1.getCode());

        given(nodeMeasureQueryPort.findById(MEASURE_ID)).willReturn(Optional.of(measure));

        assertThatThrownBy(() -> service.updateTaskPlanDate(MEASURE_ID, Map.of()))
                .isInstanceOf(CustomApiException.class);
    }

    @Test
    @DisplayName("정상 요청 - updater와 recorder가 순서대로 호출된다")
    void updateTaskPlanDate_validRequest_callsUpdaterAndRecorder() {
        NodeMeasure measure = il2Measure();
        Map<Long, TaskPlanDateChangeDto> changes = Map.of(
                1L, changeDto(1, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 3, 31))
        );

        given(nodeMeasureQueryPort.findById(MEASURE_ID)).willReturn(Optional.of(measure));
        given(taskSnapshotUpdater.updateTask(eq(MEASURE_ID), eq(changes), eq(USER_ID), any()))
                .willReturn(emptySnapshot());

        service.updateTaskPlanDate(MEASURE_ID, changes);

        verify(taskSnapshotUpdater).updateTask(eq(MEASURE_ID), eq(changes), eq(USER_ID), any());
        verify(taskHistoryRecorder).recordHistory(any(TaskUpdateSnapshotResult.class), eq(measure), eq(USER_ID), any());
    }

    @Test
    @DisplayName("여러 changes - updater에 전체 map이 전달된다")
    void updateTaskPlanDate_multipleChanges_passesAllToUpdater() {
        NodeMeasure measure = il2Measure();
        Map<Long, TaskPlanDateChangeDto> changes = Map.of(
                1L, changeDto(1, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 3, 31)),
                2L, changeDto(2, LocalDate.of(2025, 4, 1), LocalDate.of(2025, 6, 30))
        );

        given(nodeMeasureQueryPort.findById(MEASURE_ID)).willReturn(Optional.of(measure));
        given(taskSnapshotUpdater.updateTask(eq(MEASURE_ID), eq(changes), eq(USER_ID), any()))
                .willReturn(emptySnapshot());

        service.updateTaskPlanDate(MEASURE_ID, changes);

        verify(taskSnapshotUpdater).updateTask(eq(MEASURE_ID), eq(changes), eq(USER_ID), any());
        verify(taskHistoryRecorder).recordHistory(any(), eq(measure), eq(USER_ID), any());
    }
}
