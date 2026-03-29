package com.lge.winx.biz.measure.nodemeasure;

import com.lge.winx.account.access.application.UserBusinessRoleResolver;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveTaskExecutionItemRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveTaskExecutionRequest;
import com.lge.winx.biz.measure.nodemeasure.application.TaskExecutionSaveService;
import com.lge.winx.biz.measure.nodemeasure.application.component.NodeMeasureTaskHistoryRecorder;
import com.lge.winx.biz.measure.nodemeasure.application.dto.TaskUpdateSnapshotResult;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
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
import static org.mockito.Mockito.never;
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
    private NodeMeasureTaskHistoryRecorder taskHistoryRecorder;
    @Mock
    private UserBusinessRoleResolver userBusinessRoleResolver;

    @InjectMocks
    private TaskExecutionSaveService taskExecutionSaveService;

    @Test
    @DisplayName("Task 저장 - Act/FC 날짜 업데이트 후 recorder에 before/after 스냅샷 전달")
    void saveTasks_success() {
        try (MockedStatic<ContextInfoUtil> ctx = Mockito.mockStatic(ContextInfoUtil.class)) {
            ctx.when(ContextInfoUtil::getContextMemberNoToString).thenReturn("test-user");

            Long nodeMeasureId = 1L;
            MeasureTask task = createTask(101L, 1, "Action A", "01",
                    LocalDate.of(2025, 1, 1), LocalDate.of(2025, 3, 31), null, null,
                    LocalDate.of(2025, 4, 30));

            SaveTaskExecutionItemRequest item = createItemRequest(101L, "Action A 수정", "02",
                    LocalDate.of(2025, 1, 1), LocalDate.of(2025, 4, 10), "진행 중 리마크");
            SaveTaskExecutionRequest request = createRequest(nodeMeasureId, List.of(item));

            NodeMeasure measure = buildMeasure(nodeMeasureId, MeasureLevelCode.IL2, ComMeasureStatusCode.START);
            given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(measure));
            // before + after 조회 모두 같은 리스트 반환
            given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId)).willReturn(List.of(task));

            taskExecutionSaveService.saveTasks(request);

            // Task 필드 업데이트 확인
            ArgumentCaptor<MeasureTask> taskCaptor = ArgumentCaptor.forClass(MeasureTask.class);
            verify(measureTaskCommandPort).save(taskCaptor.capture());
            MeasureTask saved = taskCaptor.getValue();
            assertThat(saved.getAction()).isEqualTo("Action A 수정");
            assertThat(saved.getTaskStatusCode()).isEqualTo("02");
            assertThat(saved.getEndDate()).isEqualTo(LocalDate.of(2025, 4, 10));
            assertThat(saved.getDiffEndDay()).isEqualTo(-20);

            // recorder 1회 호출 확인
            verify(taskHistoryRecorder).recordHistory(
                    any(TaskUpdateSnapshotResult.class), eq(measure), eq("test-user"), any());
        }
    }

    @Test
    @DisplayName("저장 값이 기존과 같으면 task 히스토리 recorder를 호출하지 않는다")
    void saveTasks_noEffectiveChange_skipsRecordHistory() {
        try (MockedStatic<ContextInfoUtil> ctx = Mockito.mockStatic(ContextInfoUtil.class)) {
            ctx.when(ContextInfoUtil::getContextMemberNoToString).thenReturn("test-user");

            Long nodeMeasureId = 1L;
            MeasureTask live = createTask(101L, 1, "Action A", "01",
                    LocalDate.of(2025, 1, 1), LocalDate.of(2025, 3, 31), 0, null,
                    LocalDate.of(2025, 3, 31));
            MeasureTask afterRow = createTask(101L, 1, "Action A", "01",
                    LocalDate.of(2025, 1, 1), LocalDate.of(2025, 3, 31), 0, null,
                    LocalDate.of(2025, 3, 31));

            SaveTaskExecutionItemRequest item = createItemRequest(101L, "Action A", "01",
                    LocalDate.of(2025, 1, 1), LocalDate.of(2025, 3, 31), null);
            SaveTaskExecutionRequest request = createRequest(nodeMeasureId, List.of(item));

            NodeMeasure measure = buildMeasure(nodeMeasureId, MeasureLevelCode.IL2, ComMeasureStatusCode.START);
            given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(measure));
            given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId))
                    .willReturn(List.of(live))
                    .willReturn(List.of(afterRow));

            taskExecutionSaveService.saveTasks(request);

            verify(taskHistoryRecorder, never()).recordHistory(any(), any(), any(), any());
        }
    }

    @Test
    @DisplayName("요청에 없는 Task ID가 포함되면 예외가 발생해야 한다")
    void saveTasks_invalidTaskId_throwsException() {
        try (MockedStatic<ContextInfoUtil> ctx = Mockito.mockStatic(ContextInfoUtil.class)) {
            ctx.when(ContextInfoUtil::getContextMemberNoToString).thenReturn("test-user");

            Long nodeMeasureId = 1L;
            MeasureTask task = createTask(101L, 1, "Action A", "01",
                    LocalDate.of(2025, 1, 1), LocalDate.of(2025, 3, 31), null, null, null);
            SaveTaskExecutionItemRequest item = createItemRequest(999L, "Action X", "01",
                    LocalDate.of(2025, 1, 1), LocalDate.of(2025, 3, 31), null);
            SaveTaskExecutionRequest request = createRequest(nodeMeasureId, List.of(item));

            NodeMeasure measure = buildMeasure(nodeMeasureId, MeasureLevelCode.IL2, ComMeasureStatusCode.START);
            given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(measure));
            given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId)).willReturn(List.of(task));

            assertThatThrownBy(() -> taskExecutionSaveService.saveTasks(request))
                    .isInstanceOf(RuntimeException.class);
        }
    }

    @Test
    @DisplayName("id가 null이면 신규 Task가 INSERT된다")
    void saveTasks_nullId_insertsNewTask() {
        try (MockedStatic<ContextInfoUtil> ctx = Mockito.mockStatic(ContextInfoUtil.class)) {
            ctx.when(ContextInfoUtil::getContextMemberNoToString).thenReturn("test-user");

            Long nodeMeasureId = 1L;
            SaveTaskExecutionItemRequest item = createItemRequest(null, "New Action", "01",
                    LocalDate.of(2025, 3, 1), LocalDate.of(2025, 5, 31), "신규 리마크");
            SaveTaskExecutionRequest request = createRequest(nodeMeasureId, List.of(item));

            NodeMeasure measure = buildMeasure(nodeMeasureId, MeasureLevelCode.IL2, ComMeasureStatusCode.START);
            given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(measure));
            given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId)).willReturn(List.of());

            taskExecutionSaveService.saveTasks(request);

            ArgumentCaptor<MeasureTask> captor = ArgumentCaptor.forClass(MeasureTask.class);
            verify(measureTaskCommandPort).save(captor.capture());
            MeasureTask saved = captor.getValue();
            assertThat(saved.getId()).isNull();
            assertThat(saved.getNodeMeasureId()).isEqualTo(nodeMeasureId);
            assertThat(saved.getIsActive()).isTrue();
            assertThat(saved.getAction()).isEqualTo("New Action");
            assertThat(saved.getRemarks()).isEqualTo("신규 리마크");

            verify(taskHistoryRecorder).recordHistory(any(), eq(measure), eq("test-user"), any());
        }
    }

    @Test
    @DisplayName("요청에 포함되지 않은 기존 Task는 isActive=false로 soft-delete되고 히스토리는 남기지 않는다")
    void saveTasks_notIncludedTask_isDeactivated_noHistory() {
        try (MockedStatic<ContextInfoUtil> ctx = Mockito.mockStatic(ContextInfoUtil.class)) {
            ctx.when(ContextInfoUtil::getContextMemberNoToString).thenReturn("test-user");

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

            NodeMeasure measure = buildMeasure(nodeMeasureId, MeasureLevelCode.IL2, ComMeasureStatusCode.START);
            given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(measure));
            given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId))
                    .willReturn(List.of(task1, task2));

            taskExecutionSaveService.saveTasks(request);

            // save 2번: task1 UPDATE + task2 soft-delete
            ArgumentCaptor<MeasureTask> captor = ArgumentCaptor.forClass(MeasureTask.class);
            verify(measureTaskCommandPort, times(2)).save(captor.capture());

            MeasureTask deactivated = captor.getAllValues().stream()
                    .filter(t -> t.getId().equals(102L)).findFirst().orElseThrow();
            assertThat(deactivated.getIsActive()).isFalse();
            assertThat(deactivated.getUpdId()).isEqualTo("test-user");

            // soft-delete된 task는 after 스냅샷에서 제외되므로 recorder에는 after 결과만 전달
            // recorder 자체는 1회 호출됨 (삭제 전용 이력 메서드 없음)
            verify(taskHistoryRecorder, times(1)).recordHistory(any(), any(), any(), any());
        }
    }

    @Test
    @DisplayName("변경 없는 task도 recorder에 포함된다 (전량 캡처 정책)")
    void saveTasks_unchangedTask_isIncludedInSnapshot() {
        try (MockedStatic<ContextInfoUtil> ctx = Mockito.mockStatic(ContextInfoUtil.class)) {
            ctx.when(ContextInfoUtil::getContextMemberNoToString).thenReturn("test-user");

            Long nodeMeasureId = 1L;
            MeasureTask task1 = createTask(101L, 1, "Action A", "01",
                    LocalDate.of(2025, 1, 1), LocalDate.of(2025, 3, 31), null, null,
                    LocalDate.of(2025, 3, 31));
            MeasureTask task2 = createTask(102L, 2, "Action B", "01",
                    LocalDate.of(2025, 4, 1), LocalDate.of(2025, 6, 30), null, null,
                    LocalDate.of(2025, 6, 30));

            // task1만 수정, task2는 동일 값으로 요청
            SaveTaskExecutionItemRequest item1 = createItemRequest(101L, "Action A 수정", "02",
                    LocalDate.of(2025, 1, 1), LocalDate.of(2025, 4, 10), null);
            SaveTaskExecutionItemRequest item2 = createItemRequest(102L, "Action B", "01",
                    LocalDate.of(2025, 4, 1), LocalDate.of(2025, 6, 30), null);
            SaveTaskExecutionRequest request = createRequest(nodeMeasureId, List.of(item1, item2));

            NodeMeasure measure = buildMeasure(nodeMeasureId, MeasureLevelCode.IL2, ComMeasureStatusCode.START);
            given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(measure));
            given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId))
                    .willReturn(List.of(task1, task2));

            taskExecutionSaveService.saveTasks(request);

            // recorder는 1회 호출 (변경된 task1 + 변경 없는 task2 모두 포함)
            ArgumentCaptor<TaskUpdateSnapshotResult> snapshotCaptor =
                    ArgumentCaptor.forClass(TaskUpdateSnapshotResult.class);
            verify(taskHistoryRecorder).recordHistory(snapshotCaptor.capture(), any(), any(), any());

            TaskUpdateSnapshotResult snapshot = snapshotCaptor.getValue();
            assertThat(snapshot.getOldTaskByTrackingId()).containsKeys(1, 2);
            assertThat(snapshot.getNewTaskByTrackingId()).containsKeys(1, 2);
        }
    }

    // ===================== IL3 권한 체크 테스트 =====================

    @Test
    @DisplayName("IL3 + PMO - INSERT/DELETE 모두 허용")
    void saveTasks_il3_pmo_allowsInsertAndDelete() {
        try (MockedStatic<ContextInfoUtil> ctx = Mockito.mockStatic(ContextInfoUtil.class)) {
            ctx.when(ContextInfoUtil::getContextMemberNoToString).thenReturn("1");
            ctx.when(ContextInfoUtil::getContextMemberNoToLong).thenReturn(1L);

            Long nodeMeasureId = 1L;
            Long businessId = 10L;
            MeasureTask existing = createTask(101L, 1, "Action A", "01",
                    LocalDate.of(2025, 1, 1), LocalDate.of(2025, 3, 31), null, null,
                    LocalDate.of(2025, 3, 31));
            // 신규 INSERT 항목 (id=null), 기존 task는 요청에서 제외 → DELETE 시도
            SaveTaskExecutionItemRequest newItem = createItemRequest(null, "New Action", "01",
                    LocalDate.of(2025, 4, 1), LocalDate.of(2025, 6, 30), null);
            SaveTaskExecutionRequest request = createRequest(nodeMeasureId, List.of(newItem));

            NodeMeasure measure = buildMeasure(nodeMeasureId, businessId, MeasureLevelCode.IL3, ComMeasureStatusCode.START);
            given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(measure));
            given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId)).willReturn(List.of(existing));
            given(userBusinessRoleResolver.findRole(1L, businessId)).willReturn(Optional.of(Role.PMO));

            taskExecutionSaveService.saveTasks(request);

            verify(taskHistoryRecorder).recordHistory(any(), eq(measure), eq("1"), any());
        }
    }

    @Test
    @DisplayName("IL3 + ADMIN - INSERT/DELETE 모두 허용")
    void saveTasks_il3_admin_allowsInsertAndDelete() {
        try (MockedStatic<ContextInfoUtil> ctx = Mockito.mockStatic(ContextInfoUtil.class)) {
            ctx.when(ContextInfoUtil::getContextMemberNoToString).thenReturn("1");
            ctx.when(ContextInfoUtil::getContextMemberNoToLong).thenReturn(1L);

            Long nodeMeasureId = 1L;
            Long businessId = 10L;
            MeasureTask existing = createTask(101L, 1, "Action A", "01",
                    LocalDate.of(2025, 1, 1), LocalDate.of(2025, 3, 31), null, null,
                    LocalDate.of(2025, 3, 31));
            SaveTaskExecutionItemRequest newItem = createItemRequest(null, "New Action", "01",
                    LocalDate.of(2025, 4, 1), LocalDate.of(2025, 6, 30), null);
            SaveTaskExecutionRequest request = createRequest(nodeMeasureId, List.of(newItem));

            NodeMeasure measure = buildMeasure(nodeMeasureId, businessId, MeasureLevelCode.IL3, ComMeasureStatusCode.START);
            given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(measure));
            given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId)).willReturn(List.of(existing));
            given(userBusinessRoleResolver.findRole(1L, businessId)).willReturn(Optional.of(Role.ADMIN));

            taskExecutionSaveService.saveTasks(request);

            verify(taskHistoryRecorder).recordHistory(any(), eq(measure), eq("1"), any());
        }
    }

    @Test
    @DisplayName("IL3 + MEASURE_OWNER - INSERT 시도 시 MEASURE_EDIT_ACCESS_DENIED 예외")
    void saveTasks_il3_measureOwner_insertThrowsException() {
        try (MockedStatic<ContextInfoUtil> ctx = Mockito.mockStatic(ContextInfoUtil.class)) {
            ctx.when(ContextInfoUtil::getContextMemberNoToString).thenReturn("1");
            ctx.when(ContextInfoUtil::getContextMemberNoToLong).thenReturn(1L);

            Long nodeMeasureId = 1L;
            Long businessId = 10L;
            SaveTaskExecutionItemRequest newItem = createItemRequest(null, "New Action", "01",
                    LocalDate.of(2025, 4, 1), LocalDate.of(2025, 6, 30), null);
            SaveTaskExecutionRequest request = createRequest(nodeMeasureId, List.of(newItem));

            NodeMeasure measure = buildMeasure(nodeMeasureId, businessId, MeasureLevelCode.IL3, ComMeasureStatusCode.START);
            given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(measure));
            given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId)).willReturn(List.of());
            given(userBusinessRoleResolver.findRole(1L, businessId)).willReturn(Optional.of(Role.MEASURE_OWNER));

            assertThatThrownBy(() -> taskExecutionSaveService.saveTasks(request))
                    .isInstanceOf(CustomApiException.class)
                    .satisfies(e -> assertThat(((CustomApiException) e).getErrorCode())
                            .isEqualTo(BaseErrorCode.MEASURE_EDIT_ACCESS_DENIED));
        }
    }

    @Test
    @DisplayName("IL3 + MODULE_CONTROLLER - DELETE 시도 시 MEASURE_EDIT_ACCESS_DENIED 예외")
    void saveTasks_il3_controller_deleteThrowsException() {
        try (MockedStatic<ContextInfoUtil> ctx = Mockito.mockStatic(ContextInfoUtil.class)) {
            ctx.when(ContextInfoUtil::getContextMemberNoToString).thenReturn("1");
            ctx.when(ContextInfoUtil::getContextMemberNoToLong).thenReturn(1L);

            Long nodeMeasureId = 1L;
            Long businessId = 10L;
            MeasureTask task1 = createTask(101L, 1, "Action A", "01",
                    LocalDate.of(2025, 1, 1), LocalDate.of(2025, 3, 31), null, null,
                    LocalDate.of(2025, 3, 31));
            MeasureTask task2 = createTask(102L, 2, "Action B", "01",
                    LocalDate.of(2025, 4, 1), LocalDate.of(2025, 6, 30), null, null,
                    LocalDate.of(2025, 6, 30));
            // task2를 요청에서 제외 → DELETE 시도
            SaveTaskExecutionItemRequest item = createItemRequest(101L, "Action A", "01",
                    LocalDate.of(2025, 1, 1), LocalDate.of(2025, 3, 31), null);
            SaveTaskExecutionRequest request = createRequest(nodeMeasureId, List.of(item));

            NodeMeasure measure = buildMeasure(nodeMeasureId, businessId, MeasureLevelCode.IL3, ComMeasureStatusCode.START);
            given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(measure));
            given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId)).willReturn(List.of(task1, task2));
            given(userBusinessRoleResolver.findRole(1L, businessId)).willReturn(Optional.of(Role.MODULE_CONTROLLER));

            assertThatThrownBy(() -> taskExecutionSaveService.saveTasks(request))
                    .isInstanceOf(CustomApiException.class)
                    .satisfies(e -> assertThat(((CustomApiException) e).getErrorCode())
                            .isEqualTo(BaseErrorCode.MEASURE_EDIT_ACCESS_DENIED));
        }
    }

    @Test
    @DisplayName("IL3 + MODULE_LEADER - UPDATE만 - 성공")
    void saveTasks_il3_leader_updateOnly_success() {
        try (MockedStatic<ContextInfoUtil> ctx = Mockito.mockStatic(ContextInfoUtil.class)) {
            ctx.when(ContextInfoUtil::getContextMemberNoToString).thenReturn("1");
            ctx.when(ContextInfoUtil::getContextMemberNoToLong).thenReturn(1L);

            Long nodeMeasureId = 1L;
            Long businessId = 10L;
            MeasureTask task = createTask(101L, 1, "Action A", "01",
                    LocalDate.of(2025, 1, 1), LocalDate.of(2025, 3, 31), null, null,
                    LocalDate.of(2025, 3, 31));
            SaveTaskExecutionItemRequest item = createItemRequest(101L, "Action A 수정", "02",
                    LocalDate.of(2025, 1, 1), LocalDate.of(2025, 4, 10), null);
            SaveTaskExecutionRequest request = createRequest(nodeMeasureId, List.of(item));

            NodeMeasure measure = buildMeasure(nodeMeasureId, businessId, MeasureLevelCode.IL3, ComMeasureStatusCode.START);
            given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(measure));
            given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId)).willReturn(List.of(task));
            given(userBusinessRoleResolver.findRole(1L, businessId)).willReturn(Optional.of(Role.MODULE_LEADER));

            taskExecutionSaveService.saveTasks(request);

            verify(taskHistoryRecorder).recordHistory(any(), eq(measure), eq("1"), any());
        }
    }

    @Test
    @DisplayName("IL3 + 역할 없음 - MEASURE_EDIT_ACCESS_DENIED 예외")
    void saveTasks_il3_noRole_throwsException() {
        try (MockedStatic<ContextInfoUtil> ctx = Mockito.mockStatic(ContextInfoUtil.class)) {
            ctx.when(ContextInfoUtil::getContextMemberNoToString).thenReturn("1");
            ctx.when(ContextInfoUtil::getContextMemberNoToLong).thenReturn(1L);

            Long nodeMeasureId = 1L;
            Long businessId = 10L;
            SaveTaskExecutionItemRequest item = createItemRequest(101L, "Action A", "01",
                    LocalDate.of(2025, 1, 1), LocalDate.of(2025, 3, 31), null);
            SaveTaskExecutionRequest request = createRequest(nodeMeasureId, List.of(item));

            NodeMeasure measure = buildMeasure(nodeMeasureId, businessId, MeasureLevelCode.IL3, ComMeasureStatusCode.START);
            given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(measure));
            given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId)).willReturn(List.of());
            given(userBusinessRoleResolver.findRole(1L, businessId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> taskExecutionSaveService.saveTasks(request))
                    .isInstanceOf(CustomApiException.class)
                    .satisfies(e -> assertThat(((CustomApiException) e).getErrorCode())
                            .isEqualTo(BaseErrorCode.MEASURE_EDIT_ACCESS_DENIED));
        }
    }

    @Test
    @DisplayName("IL2 - MEASURE_OWNER도 INSERT/DELETE 자유롭게 가능")
    void saveTasks_il2_measureOwner_allowsInsertAndDelete() {
        try (MockedStatic<ContextInfoUtil> ctx = Mockito.mockStatic(ContextInfoUtil.class)) {
            ctx.when(ContextInfoUtil::getContextMemberNoToString).thenReturn("1");

            Long nodeMeasureId = 1L;
            Long businessId = 10L;
            MeasureTask existing = createTask(101L, 1, "Action A", "01",
                    LocalDate.of(2025, 1, 1), LocalDate.of(2025, 3, 31), null, null,
                    LocalDate.of(2025, 3, 31));
            SaveTaskExecutionItemRequest newItem = createItemRequest(null, "New Action", "01",
                    LocalDate.of(2025, 4, 1), LocalDate.of(2025, 6, 30), null);
            SaveTaskExecutionRequest request = createRequest(nodeMeasureId, List.of(newItem));

            NodeMeasure measure = buildMeasure(nodeMeasureId, businessId, MeasureLevelCode.IL2, ComMeasureStatusCode.START);
            given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(measure));
            given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId)).willReturn(List.of(existing));

            taskExecutionSaveService.saveTasks(request);

            verify(taskHistoryRecorder).recordHistory(any(), eq(measure), eq("1"), any());
        }
    }

    // ===================== 픽스처 헬퍼 메서드 =====================

    private NodeMeasure buildMeasure(Long id, MeasureLevelCode level, ComMeasureStatusCode status) {
        return buildMeasure(id, null, level, status);
    }

    private NodeMeasure buildMeasure(Long id, Long businessId, MeasureLevelCode level, ComMeasureStatusCode status) {
        NodeMeasure m = new NodeMeasure();
        m.setId(id);
        m.setNodeBusinessId(businessId);
        m.setMeasureLevelCode(level.getCode());
        m.setMeasureStatusCode(status.getCode());
        return m;
    }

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
            LocalDate actFcStartDate, LocalDate actFcEndDate, String remarks) {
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
