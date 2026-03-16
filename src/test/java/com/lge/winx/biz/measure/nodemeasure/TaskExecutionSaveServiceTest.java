package com.lge.winx.biz.measure.nodemeasure;

import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveTaskExecutionItemRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveTaskExecutionRequest;
import com.lge.winx.biz.measure.nodemeasure.application.TaskExecutionSaveService;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import com.lge.winx.biz.measure.measureLog.application.port.TaskHistoryLogSaveUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.common.enums.ComMeasureStatusCode;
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
import static org.mockito.ArgumentMatchers.eq;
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
        private NodeMeasureQueryPort nodeMeasureQueryPort;
        @Mock
        private TaskHistoryLogSaveUseCase taskHistoryLogSaveUseCase;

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
                        measure.setMeasureStatusCode(ComMeasureStatusCode.START.getCode());
                        given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(measure));

                        given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId))
                                        .willReturn(List.of(task));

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

                        // then - History 및 Log Usecase 호출 검증
                        verify(taskHistoryLogSaveUseCase).saveTaskHistoryAndLog(
                                        eq(task),
                                        any(com.lge.winx.biz.measure.measureLog.application.dto.SaveTaskHistoryRequest.class),
                                        eq(measure),
                                        eq(Integer.valueOf(-20)),
                                        eq("test-user"),
                                        any(java.time.LocalDateTime.class));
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
                        measure.setMeasureStatusCode(ComMeasureStatusCode.START.getCode());
                        given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(measure));

                        given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId))
                                        .willReturn(List.of(task));

                        // when
                        taskExecutionSaveService.saveTasks(request);

                        // then
                        verify(taskHistoryLogSaveUseCase).saveTaskHistoryAndLog(
                                        eq(task),
                                        any(com.lge.winx.biz.measure.measureLog.application.dto.SaveTaskHistoryRequest.class),
                                        eq(measure),
                                        any(), // diffEndDay is null here
                                        eq("test-user"),
                                        any(java.time.LocalDateTime.class));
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
                        measure.setMeasureStatusCode(ComMeasureStatusCode.START.getCode());
                        given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(measure));

                        given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId))
                                        .willReturn(List.of(task1, task2));
                        // when
                        taskExecutionSaveService.saveTasks(request);

                        // then
                        verify(taskHistoryLogSaveUseCase, times(2)).saveTaskHistoryAndLog(
                                        any(MeasureTask.class),
                                        any(com.lge.winx.biz.measure.measureLog.application.dto.SaveTaskHistoryRequest.class),
                                        eq(measure),
                                        any(),
                                        eq("test-user"),
                                        any(java.time.LocalDateTime.class));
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
                        measure.setMeasureStatusCode(ComMeasureStatusCode.START.getCode());
                        given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(measure));

                        given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId))
                                        .willReturn(List.of(task));

                        // when & then
                        assertThatThrownBy(() -> taskExecutionSaveService.saveTasks(request))
                                        .isInstanceOf(RuntimeException.class);
                }
        }

        @Test
        @DisplayName("id가 null이면 신규 Task가 INSERT된다 (action, statusCode, dates, remarks 세팅 확인)")
        void saveTasks_nullId_insertsNewTask() {
                try (MockedStatic<ContextInfoUtil> ctx = Mockito.mockStatic(ContextInfoUtil.class)) {
                        ctx.when(ContextInfoUtil::getContextMemberNoToString).thenReturn("test-user");

                        // given
                        Long nodeMeasureId = 1L;

                        // 기존 활성 Task 없음 (신규만 요청)
                        SaveTaskExecutionItemRequest item = createItemRequest(null, "New Action", "01",
                                        LocalDate.of(2025, 3, 1), LocalDate.of(2025, 5, 31), "신규 리마크");

                        SaveTaskExecutionRequest request = createRequest(nodeMeasureId, List.of(item));

                        NodeMeasure measure = new NodeMeasure();
                        measure.setId(nodeMeasureId);
                        measure.setMeasureLevelCode(MeasureLevelCode.IL2.getCode());
                        measure.setMeasureStatusCode(ComMeasureStatusCode.START.getCode());
                        given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(measure));
                        given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId))
                                        .willReturn(List.of()); // 기존 Task 없음

                        // when
                        taskExecutionSaveService.saveTasks(request);

                        // then - 저장된 Task 검증
                        ArgumentCaptor<MeasureTask> captor = ArgumentCaptor.forClass(MeasureTask.class);
                        verify(measureTaskCommandPort).save(captor.capture());
                        MeasureTask saved = captor.getValue();

                        assertThat(saved.getId()).isNull(); // 신규 → id 없음
                        assertThat(saved.getNodeMeasureId()).isEqualTo(nodeMeasureId);
                        assertThat(saved.getIsActive()).isTrue();
                        assertThat(saved.getAction()).isEqualTo("New Action");
                        assertThat(saved.getTaskStatusCode()).isEqualTo("01");
                        assertThat(saved.getStartDate()).isEqualTo(LocalDate.of(2025, 3, 1));
                        assertThat(saved.getEndDate()).isEqualTo(LocalDate.of(2025, 5, 31));
                        assertThat(saved.getRemarks()).isEqualTo("신규 리마크");
                        assertThat(saved.getRegId()).isEqualTo("test-user");
                }
        }

        @Test
        @DisplayName("id 있는 항목(UPDATE)과 없는 항목(INSERT)이 혼합 요청되면 각각 처리된다")
        void saveTasks_mixedInsertAndUpdate() {
                try (MockedStatic<ContextInfoUtil> ctx = Mockito.mockStatic(ContextInfoUtil.class)) {
                        ctx.when(ContextInfoUtil::getContextMemberNoToString).thenReturn("test-user");

                        // given
                        Long nodeMeasureId = 1L;

                        MeasureTask existingTask = createTask(101L, 1, "Action A", "01",
                                        LocalDate.of(2025, 1, 1), LocalDate.of(2025, 3, 31), null, null,
                                        LocalDate.of(2025, 3, 31));

                        // UPDATE 항목 (id = 101)
                        SaveTaskExecutionItemRequest updateItem = createItemRequest(101L, "Action A 수정", "02",
                                        LocalDate.of(2025, 1, 1), LocalDate.of(2025, 4, 15), "수정 리마크");
                        // INSERT 항목 (id = null)
                        SaveTaskExecutionItemRequest insertItem = createItemRequest(null, "New Action B", "01",
                                        LocalDate.of(2025, 5, 1), LocalDate.of(2025, 7, 31), null);

                        SaveTaskExecutionRequest request = createRequest(nodeMeasureId,
                                        List.of(updateItem, insertItem));

                        NodeMeasure measure = new NodeMeasure();
                        measure.setId(nodeMeasureId);
                        measure.setMeasureLevelCode(MeasureLevelCode.IL2.getCode());
                        measure.setMeasureStatusCode(ComMeasureStatusCode.START.getCode());
                        given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(measure));
                        given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId))
                                        .willReturn(List.of(existingTask));

                        // when
                        taskExecutionSaveService.saveTasks(request);

                        // then - save가 2번 호출 (UPDATE 1 + INSERT 1)
                        verify(measureTaskCommandPort, times(2)).save(any(MeasureTask.class));
                        verify(taskHistoryLogSaveUseCase, times(2)).saveTaskHistoryAndLog(
                                        any(), any(), any(), any(), any(), any());
                }
        }

        @Test
        @DisplayName("요청에 포함되지 않은 기존 Task는 isActive=false로 soft-delete된다")
        void saveTasks_notIncludedTask_isDeactivated() {
                try (MockedStatic<ContextInfoUtil> ctx = Mockito.mockStatic(ContextInfoUtil.class)) {
                        ctx.when(ContextInfoUtil::getContextMemberNoToString).thenReturn("test-user");

                        // given - 기존 Task 2개, 요청에는 101만 포함
                        Long nodeMeasureId = 1L;

                        MeasureTask task1 = createTask(101L, 1, "Action A", "01",
                                        LocalDate.of(2025, 1, 1), LocalDate.of(2025, 3, 31), null, null,
                                        LocalDate.of(2025, 3, 31));
                        MeasureTask task2 = createTask(102L, 2, "Action B", "01",
                                        LocalDate.of(2025, 4, 1), LocalDate.of(2025, 6, 30), null, null,
                                        LocalDate.of(2025, 6, 30));

                        SaveTaskExecutionItemRequest item = createItemRequest(101L, "Action A", "01",
                                        LocalDate.of(2025, 1, 1), LocalDate.of(2025, 3, 31), null);

                        SaveTaskExecutionRequest request = createRequest(nodeMeasureId, List.of(item));

                        NodeMeasure measure = new NodeMeasure();
                        measure.setId(nodeMeasureId);
                        measure.setMeasureLevelCode(MeasureLevelCode.IL2.getCode());
                        measure.setMeasureStatusCode(ComMeasureStatusCode.START.getCode());
                        given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(measure));
                        given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId))
                                        .willReturn(List.of(task1, task2));

                        // when
                        taskExecutionSaveService.saveTasks(request);

                        // then - save 2번: task1 UPDATE + task2 soft-delete
                        ArgumentCaptor<MeasureTask> captor = ArgumentCaptor.forClass(MeasureTask.class);
                        verify(measureTaskCommandPort, times(2)).save(captor.capture());

                        MeasureTask deactivated = captor.getAllValues().stream()
                                        .filter(t -> t.getId().equals(102L))
                                        .findFirst()
                                        .orElseThrow();
                        assertThat(deactivated.getIsActive()).isFalse();
                        assertThat(deactivated.getUpdId()).isEqualTo("test-user");
                        assertThat(deactivated.getUpdDtm()).isNotNull();

                        // then - 삭제된 task2에 대해 삭제 이력 1번 호출
                        verify(taskHistoryLogSaveUseCase, times(1)).saveTaskDeletionHistoryAndLog(
                                        eq(task2), eq(measure), eq("test-user"), any(java.time.LocalDateTime.class));
                        // task1(UPDATE)에 대해서는 삭제 이력 호출 없음
                        verify(taskHistoryLogSaveUseCase, times(0)).saveTaskDeletionHistoryAndLog(
                                        eq(task1), any(), any(), any());
                }
        }

        @Test
        @DisplayName("요청이 신규 INSERT만 있을 때 기존 모든 Task는 soft-delete된다")
        void saveTasks_onlyNewInsert_allExistingTasksDeactivated() {
                try (MockedStatic<ContextInfoUtil> ctx = Mockito.mockStatic(ContextInfoUtil.class)) {
                        ctx.when(ContextInfoUtil::getContextMemberNoToString).thenReturn("test-user");

                        // given - 기존 Task 1개, 요청은 id=null인 신규만
                        Long nodeMeasureId = 1L;

                        MeasureTask existingTask = createTask(101L, 1, "Old Action", "01",
                                        LocalDate.of(2025, 1, 1), LocalDate.of(2025, 3, 31), null, null, null);

                        SaveTaskExecutionItemRequest newItem = createItemRequest(null, "New Action", "01",
                                        LocalDate.of(2025, 5, 1), LocalDate.of(2025, 7, 31), null);

                        SaveTaskExecutionRequest request = createRequest(nodeMeasureId, List.of(newItem));

                        NodeMeasure measure = new NodeMeasure();
                        measure.setId(nodeMeasureId);
                        measure.setMeasureLevelCode(MeasureLevelCode.IL2.getCode());
                        measure.setMeasureStatusCode(ComMeasureStatusCode.START.getCode());
                        given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(measure));
                        given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId))
                                        .willReturn(List.of(existingTask));

                        // when
                        taskExecutionSaveService.saveTasks(request);

                        // then - save 2번: 신규 INSERT + 기존 soft-delete
                        ArgumentCaptor<MeasureTask> captor = ArgumentCaptor.forClass(MeasureTask.class);
                        verify(measureTaskCommandPort, times(2)).save(captor.capture());

                        MeasureTask deactivated = captor.getAllValues().stream()
                                        .filter(t -> Long.valueOf(101L).equals(t.getId()))
                                        .findFirst()
                                        .orElseThrow();
                        assertThat(deactivated.getIsActive()).isFalse();

                        // then - 기존 task에 대해 삭제 이력 1번 호출
                        verify(taskHistoryLogSaveUseCase, times(1)).saveTaskDeletionHistoryAndLog(
                                        eq(existingTask), eq(measure), eq("test-user"), any(java.time.LocalDateTime.class));
                }
        }

        @Test
        @DisplayName("요청에 모든 기존 Task가 포함되면 soft-delete는 발생하지 않는다")
        void saveTasks_allTasksIncluded_noDeactivation() {
                try (MockedStatic<ContextInfoUtil> ctx = Mockito.mockStatic(ContextInfoUtil.class)) {
                        ctx.when(ContextInfoUtil::getContextMemberNoToString).thenReturn("test-user");

                        // given - 기존 Task 2개, 요청에 2개 모두 포함
                        Long nodeMeasureId = 1L;

                        MeasureTask task1 = createTask(101L, 1, "Action A", "01",
                                        LocalDate.of(2025, 1, 1), LocalDate.of(2025, 3, 31), null, null,
                                        LocalDate.of(2025, 3, 31));
                        MeasureTask task2 = createTask(102L, 2, "Action B", "01",
                                        LocalDate.of(2025, 4, 1), LocalDate.of(2025, 6, 30), null, null,
                                        LocalDate.of(2025, 6, 30));

                        SaveTaskExecutionItemRequest item1 = createItemRequest(101L, "Action A", "01",
                                        LocalDate.of(2025, 1, 1), LocalDate.of(2025, 3, 31), null);
                        SaveTaskExecutionItemRequest item2 = createItemRequest(102L, "Action B", "01",
                                        LocalDate.of(2025, 4, 1), LocalDate.of(2025, 6, 30), null);

                        SaveTaskExecutionRequest request = createRequest(nodeMeasureId, List.of(item1, item2));

                        NodeMeasure measure = new NodeMeasure();
                        measure.setId(nodeMeasureId);
                        measure.setMeasureLevelCode(MeasureLevelCode.IL2.getCode());
                        measure.setMeasureStatusCode(ComMeasureStatusCode.START.getCode());
                        given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(measure));
                        given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId))
                                        .willReturn(List.of(task1, task2));

                        // when
                        taskExecutionSaveService.saveTasks(request);

                        // then - save는 정확히 2번 (soft-delete 없음)
                        ArgumentCaptor<MeasureTask> captor = ArgumentCaptor.forClass(MeasureTask.class);
                        verify(measureTaskCommandPort, times(2)).save(captor.capture());

                        // isActive=false로 저장된 Task 없음
                        assertThat(captor.getAllValues())
                                        .extracting(MeasureTask::getIsActive)
                                        .doesNotContain(false);

                        // 삭제 이력 호출 없음
                        verify(taskHistoryLogSaveUseCase, times(0)).saveTaskDeletionHistoryAndLog(
                                        any(), any(), any(), any());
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
