package com.lge.winx.biz.measure.nodemeasure;

import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveTaskExecutionItemRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveTaskExecutionRequest;
import com.lge.winx.biz.measure.nodemeasure.application.TaskExecutionSaveService;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTaskHistory;
import com.lge.winx.biz.measure.nodemeasure.application.dto.MeasureTaskHistoryCreateCommand;
import com.lge.winx.biz.measure.shared.persistence.mapper.MeasureTaskHistoryMapper;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskHistoryCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskHistoryQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.measure.measureLog.persistence.port.MeasureLogCommandPort;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.common.enums.ComMeasureLogTargetCode;
import com.lge.winx.common.enums.ComMeasureLogTypeCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class TaskExecutionSaveServiceTest {

        @Mock
        private MeasureTaskQueryPort measureTaskQueryPort;
        @Mock
        private MeasureTaskCommandPort measureTaskCommandPort;
        @Mock
        private MeasureTaskHistoryCommandPort measureTaskHistoryCommandPort;
        @Mock
        private MeasureTaskHistoryQueryPort measureTaskHistoryQueryPort;
        @Mock
        private NodeMeasureQueryPort nodeMeasureQueryPort;
        @Mock
        private MeasureLogCommandPort measureLogCommandPort;

        @Spy
        private MeasureTaskHistoryMapper measureTaskHistoryMapper = new MeasureTaskHistoryMapper();

        @InjectMocks
        private TaskExecutionSaveService taskExecutionSaveService;

        @Test
        @DisplayName("Task 저장 - Act/FC 날짜 업데이트 및 이력 저장")
        void saveTasks_success() {
                try (MockedStatic<ContextInfoUtil> ctx = Mockito.mockStatic(ContextInfoUtil.class)) {
                        ctx.when(ContextInfoUtil::getContextMemberNoToString).thenReturn("test-user");

                        // given
                        Long nodeMeasureId = 1L;

                        MeasureTask task = createTask(101L, 1, "Action A", "01",
                                        LocalDate.of(2025, 1, 1), LocalDate.of(2025, 3, 31), null, null,
                                        LocalDate.of(2025, 4, 30));

                        SaveTaskExecutionItemRequest item = createItemRequest(101L, "Action A 수정", "02",
                                        LocalDate.of(2025, 1, 1), LocalDate.of(2025, 4, 10), "진행 중 리마크");

                        SaveTaskExecutionRequest request = createRequest(nodeMeasureId, List.of(item));

                        NodeMeasure measure = new NodeMeasure();
                        measure.setId(nodeMeasureId);
                        measure.setMeasureLevelCode(MeasureLevelCode.IL2.getCode());
                        given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(measure));

                        given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId))
                                        .willReturn(List.of(task));
                        given(measureTaskHistoryQueryPort.findMaxVersionByMeasureTaskId(101L))
                                        .willReturn(Optional.of(2)); // max = 2 → 새 version = 3

                        given(measureTaskHistoryCommandPort.save(any(MeasureTaskHistory.class)))
                                        .willAnswer(invocation -> {
                                                MeasureTaskHistory h = invocation.getArgument(0);
                                                h.setId(999L);
                                                return h;
                                        });

                        // when
                        taskExecutionSaveService.saveTasks(request);

                        // then - Task 저장 검증
                        ArgumentCaptor<MeasureTask> taskCaptor = ArgumentCaptor.forClass(MeasureTask.class);
                        verify(measureTaskCommandPort).save(taskCaptor.capture());
                        MeasureTask saved = taskCaptor.getValue();
                        assertThat(saved.getAction()).isEqualTo("Action A 수정");
                        assertThat(saved.getTaskStatusCode()).isEqualTo("02");
                        assertThat(saved.getEndDate()).isEqualTo(LocalDate.of(2025, 4, 10));
                        assertThat(saved.getDiffEndDay()).isEqualTo(-20);
                        assertThat(saved.getUpdId()).isEqualTo("test-user");

                        // then - History 저장 검증
                        ArgumentCaptor<MeasureTaskHistory> historyCaptor = ArgumentCaptor
                                        .forClass(MeasureTaskHistory.class);
                        verify(measureTaskHistoryCommandPort).save(historyCaptor.capture());
                        MeasureTaskHistory history = historyCaptor.getValue();
                        assertThat(history.getVersion()).isEqualTo(3);
                        assertThat(history.getIsChangedAction()).isTrue();
                        assertThat(history.getIsChangedTaskStatusCode()).isTrue();
                        assertThat(history.getIsChangedEndDate()).isTrue();
                        assertThat(history.getIsChangedStartDate()).isFalse();

                        // then - MeasureLog 저장 검증 (업데이트)
                        verify(measureLogCommandPort).save(
                                        nodeMeasureId,
                                        MeasureLevelCode.IL2.getCode(),
                                        ComMeasureLogTargetCode.TASK.getCode(),
                                        ComMeasureLogTypeCode.TASK_UPDATE.getCode(),
                                        999L);
                }
        }

        @Test
        @DisplayName("Task 저장 - 최초 이력이면 version = 1")
        void saveTasks_firstHistory_versionIsOne() {
                try (MockedStatic<ContextInfoUtil> ctx = Mockito.mockStatic(ContextInfoUtil.class)) {
                        ctx.when(ContextInfoUtil::getContextMemberNoToString).thenReturn("test-user");

                        // given
                        Long nodeMeasureId = 1L;

                        MeasureTask task = createTask(101L, 1, "Action A", "01",
                                        LocalDate.of(2025, 1, 1), LocalDate.of(2025, 3, 31), null, null, null);

                        SaveTaskExecutionItemRequest item = createItemRequest(101L, "Action A", "01",
                                        LocalDate.of(2025, 1, 1), LocalDate.of(2025, 3, 31), null);

                        SaveTaskExecutionRequest request = createRequest(nodeMeasureId, List.of(item));

                        NodeMeasure measure = new NodeMeasure();
                        measure.setId(nodeMeasureId);
                        measure.setMeasureLevelCode(MeasureLevelCode.IL2.getCode());
                        given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(measure));

                        given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId))
                                        .willReturn(List.of(task));
                        given(measureTaskHistoryQueryPort.findMaxVersionByMeasureTaskId(101L))
                                        .willReturn(Optional.empty());

                        given(measureTaskHistoryCommandPort.save(any(MeasureTaskHistory.class)))
                                        .willAnswer(invocation -> {
                                                MeasureTaskHistory h = invocation.getArgument(0);
                                                h.setId(999L);
                                                return h;
                                        });

                        // when
                        taskExecutionSaveService.saveTasks(request);

                        // then
                        ArgumentCaptor<MeasureTaskHistory> historyCaptor = ArgumentCaptor
                                        .forClass(MeasureTaskHistory.class);
                        verify(measureTaskHistoryCommandPort).save(historyCaptor.capture());
                        assertThat(historyCaptor.getValue().getVersion()).isEqualTo(1);

                        // then - MeasureLog 저장 검증 (최초 작성 = CREATE)
                        verify(measureLogCommandPort).save(
                                        nodeMeasureId,
                                        MeasureLevelCode.IL2.getCode(),
                                        ComMeasureLogTargetCode.TASK.getCode(),
                                        ComMeasureLogTypeCode.TASK_CREATE.getCode(),
                                        999L);
                }
        }

        @Test
        @DisplayName("Task 저장 - 여러 Task 각각 독립적인 version으로 저장")
        void saveTasks_multipleItems_independentVersions() {
                try (MockedStatic<ContextInfoUtil> ctx = Mockito.mockStatic(ContextInfoUtil.class)) {
                        ctx.when(ContextInfoUtil::getContextMemberNoToString).thenReturn("test-user");

                        // given
                        Long nodeMeasureId = 1L;

                        MeasureTask task1 = createTask(101L, 1, "Action A", "01",
                                        LocalDate.of(2025, 1, 1), LocalDate.of(2025, 3, 31), null, null, null);
                        MeasureTask task2 = createTask(102L, 2, "Action B", "02",
                                        LocalDate.of(2025, 4, 1), LocalDate.of(2025, 6, 30), null, null, null);

                        SaveTaskExecutionItemRequest item1 = createItemRequest(101L, "Action A", "02",
                                        LocalDate.of(2025, 1, 1), LocalDate.of(2025, 4, 10), null);
                        SaveTaskExecutionItemRequest item2 = createItemRequest(102L, "Action B", "03",
                                        LocalDate.of(2025, 4, 1), LocalDate.of(2025, 7, 15), null);

                        SaveTaskExecutionRequest request = createRequest(nodeMeasureId, List.of(item1, item2));

                        NodeMeasure measure = new NodeMeasure();
                        measure.setId(nodeMeasureId);
                        measure.setMeasureLevelCode(MeasureLevelCode.IL2.getCode());
                        given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(measure));

                        given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId))
                                        .willReturn(List.of(task1, task2));
                        given(measureTaskHistoryQueryPort.findMaxVersionByMeasureTaskId(101L))
                                        .willReturn(Optional.of(5));
                        given(measureTaskHistoryQueryPort.findMaxVersionByMeasureTaskId(102L))
                                        .willReturn(Optional.empty());

                        given(measureTaskHistoryCommandPort.save(any(MeasureTaskHistory.class)))
                                        .willAnswer(invocation -> {
                                                MeasureTaskHistory h = invocation.getArgument(0);
                                                h.setId(999L);
                                                return h;
                                        });

                        // when
                        taskExecutionSaveService.saveTasks(request);

                        // then
                        ArgumentCaptor<MeasureTaskHistory> historyCaptor = ArgumentCaptor
                                        .forClass(MeasureTaskHistory.class);
                        verify(measureTaskHistoryCommandPort, times(2)).save(historyCaptor.capture());

                        List<MeasureTaskHistory> histories = historyCaptor.getAllValues();
                        assertThat(histories.get(0).getVersion()).isEqualTo(6);
                        assertThat(histories.get(1).getVersion()).isEqualTo(1);

                        // then - MeasureLog 저장 검증 (하나는 UPDATE, 하나는 CREATE)
                        verify(measureLogCommandPort, times(1)).save(
                                        nodeMeasureId,
                                        MeasureLevelCode.IL2.getCode(),
                                        ComMeasureLogTargetCode.TASK.getCode(),
                                        ComMeasureLogTypeCode.TASK_UPDATE.getCode(),
                                        999L);
                        verify(measureLogCommandPort, times(1)).save(
                                        nodeMeasureId,
                                        MeasureLevelCode.IL2.getCode(),
                                        ComMeasureLogTargetCode.TASK.getCode(),
                                        ComMeasureLogTypeCode.TASK_CREATE.getCode(),
                                        999L);
                }
        }

        @Test
        @DisplayName("요청에 없는 Task ID가 포함되면 예외가 발생해야 한다")
        void saveTasks_invalidTaskId_throwsException() {
                try (MockedStatic<ContextInfoUtil> ctx = Mockito.mockStatic(ContextInfoUtil.class)) {
                        ctx.when(ContextInfoUtil::getContextMemberNoToString).thenReturn("test-user");

                        // given
                        Long nodeMeasureId = 1L;

                        MeasureTask task = createTask(101L, 1, "Action A", "01",
                                        LocalDate.of(2025, 1, 1), LocalDate.of(2025, 3, 31), null, null, null);

                        SaveTaskExecutionItemRequest item = createItemRequest(999L, "Action X", "01",
                                        LocalDate.of(2025, 1, 1), LocalDate.of(2025, 3, 31), null);

                        SaveTaskExecutionRequest request = createRequest(nodeMeasureId, List.of(item));

                        NodeMeasure measure = new NodeMeasure();
                        measure.setId(nodeMeasureId);
                        measure.setMeasureLevelCode(MeasureLevelCode.IL2.getCode());
                        given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(measure));

                        given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId))
                                        .willReturn(List.of(task));

                        // when & then
                        assertThatThrownBy(() -> taskExecutionSaveService.saveTasks(request))
                                        .isInstanceOf(RuntimeException.class);
                }
        }

        // ===================== 픽스처 헬퍼 메서드 =====================

        private MeasureTask createTask(Long id, Integer trackingId, String action, String statusCode,
                        LocalDate startDate, LocalDate endDate,
                        Integer diffEndDay, String remarks, LocalDate planEndDate) {
                MeasureTask task = new MeasureTask();
                task.setId(id);
                task.setTrackingId(trackingId);
                task.setAction(action);
                task.setTaskStatusCode(statusCode);
                task.setStartDate(startDate);
                task.setEndDate(endDate);
                task.setDiffEndDay(diffEndDay);
                task.setRemarks(remarks);
                task.setPlanEndDate(planEndDate);
                return task;
        }

        private SaveTaskExecutionItemRequest createItemRequest(Long id, String action, String statusCode,
                        LocalDate actFcStartDate, LocalDate actFcEndDate,
                        String remarks) {
                SaveTaskExecutionItemRequest req = new SaveTaskExecutionItemRequest();
                setField(req, "id", id);
                setField(req, "action", action);
                setField(req, "taskStatusCode", statusCode);
                setField(req, "actFcStartDate", actFcStartDate);
                setField(req, "actFcEndDate", actFcEndDate);
                setField(req, "remarks", remarks);
                return req;
        }

        private SaveTaskExecutionRequest createRequest(Long nodeMeasureId,
                        List<SaveTaskExecutionItemRequest> tasks) {
                SaveTaskExecutionRequest req = new SaveTaskExecutionRequest();
                setField(req, "nodeMeasureId", nodeMeasureId);
                setField(req, "tasks", tasks);
                return req;
        }

        private void setField(Object target, String fieldName, Object value) {
                try {
                        Field field = target.getClass().getDeclaredField(fieldName);
                        field.setAccessible(true);
                        field.set(target, value);
                } catch (Exception e) {
                        throw new RuntimeException("Failed to set field: " + fieldName, e);
                }
        }
}
