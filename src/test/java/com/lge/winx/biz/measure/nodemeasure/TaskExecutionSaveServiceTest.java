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
            ctx.when(ContextInfoUtil::getContextMemberNoToString).thenReturn("1");

            Long nodeMeasureId = 1L;
            MeasureTask task = createTask(101L, 1, "Action A", "01",
                    LocalDate.of(2025, 1, 1), LocalDate.of(2025, 3, 31), null, null,
                    LocalDate.of(2025, 4, 30));

            SaveTaskExecutionItemRequest item = createItemRequest(101L, "Action A 수정", "02",
                    LocalDate.of(2025, 1, 1), LocalDate.of(2025, 4, 10), "진행 중 리마크");
            SaveTaskExecutionRequest request = createRequest(nodeMeasureId, List.of(item));

            NodeMeasure measure = buildMeasure(nodeMeasureId, MeasureLevelCode.IL2, ComMeasureStatusCode.START);
            given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(measure));
            given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId)).willReturn(List.of(task));
            given(userBusinessRoleResolver.findRole(1L, null)).willReturn(Optional.of(Role.MEASURE_OWNER));

            taskExecutionSaveService.saveTasks(request);

            ArgumentCaptor<MeasureTask> taskCaptor = ArgumentCaptor.forClass(MeasureTask.class);
            verify(measureTaskCommandPort).save(taskCaptor.capture());
            MeasureTask saved = taskCaptor.getValue();
            assertThat(saved.getAction()).isEqualTo("Action A 수정");
            assertThat(saved.getTaskStatusCode()).isEqualTo("02");
            assertThat(saved.getEndDate()).isEqualTo(LocalDate.of(2025, 4, 10));
            assertThat(saved.getDiffEndDay()).isEqualTo(-20);

            verify(taskHistoryRecorder).recordHistory(
                    any(TaskUpdateSnapshotResult.class), eq(measure), eq("1"), any());
        }
    }

    @Test
    @DisplayName("저장 값이 기존과 같으면 recorder에 전달되는 스냅샷에 변경이 없다")
    void saveTasks_noEffectiveChange_snapshotHasNoDiff() {
        try (MockedStatic<ContextInfoUtil> ctx = Mockito.mockStatic(ContextInfoUtil.class)) {
            ctx.when(ContextInfoUtil::getContextMemberNoToString).thenReturn("1");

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
            given(userBusinessRoleResolver.findRole(1L, null)).willReturn(Optional.of(Role.MEASURE_OWNER));

            taskExecutionSaveService.saveTasks(request);

            // 서비스는 recorder를 항상 호출하고, recorder 내부에서 diff 없으면 스킵한다
            // 단위 테스트에서는 recorder가 Mock이므로 스냅샷의 hasTaskChanges=false 임을 검증한다
            ArgumentCaptor<TaskUpdateSnapshotResult> captor =
                    ArgumentCaptor.forClass(TaskUpdateSnapshotResult.class);
            verify(taskHistoryRecorder).recordHistory(captor.capture(), any(), any(), any());
            assertThat(captor.getValue().hasTaskChanges()).isFalse();
        }
    }

    @Test
    @DisplayName("요청에 없는 Task ID가 포함되면 예외가 발생해야 한다")
    void saveTasks_invalidTaskId_throwsException() {
        try (MockedStatic<ContextInfoUtil> ctx = Mockito.mockStatic(ContextInfoUtil.class)) {
            ctx.when(ContextInfoUtil::getContextMemberNoToString).thenReturn("1");

            Long nodeMeasureId = 1L;
            MeasureTask task = createTask(101L, 1, "Action A", "01",
                    LocalDate.of(2025, 1, 1), LocalDate.of(2025, 3, 31), null, null, null);
            SaveTaskExecutionItemRequest item = createItemRequest(999L, "Action X", "01",
                    LocalDate.of(2025, 1, 1), LocalDate.of(2025, 3, 31), null);
            SaveTaskExecutionRequest request = createRequest(nodeMeasureId, List.of(item));

            NodeMeasure measure = buildMeasure(nodeMeasureId, MeasureLevelCode.IL2, ComMeasureStatusCode.START);
            given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(measure));
            given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId)).willReturn(List.of(task));
            given(userBusinessRoleResolver.findRole(1L, null)).willReturn(Optional.of(Role.MEASURE_OWNER));

            assertThatThrownBy(() -> taskExecutionSaveService.saveTasks(request))
                    .isInstanceOf(CustomApiException.class)
                    .satisfies(e -> assertThat(((CustomApiException) e).getErrorCode())
                            .isEqualTo(BaseErrorCode.INVALID_REQUEST));
        }
    }

    @Test
    @DisplayName("id가 null이면 신규 Task가 INSERT된다")
    void saveTasks_nullId_insertsNewTask() {
        try (MockedStatic<ContextInfoUtil> ctx = Mockito.mockStatic(ContextInfoUtil.class)) {
            ctx.when(ContextInfoUtil::getContextMemberNoToString).thenReturn("1");

            Long nodeMeasureId = 1L;
            SaveTaskExecutionItemRequest item = createItemRequestWithTrackingId(null, "New Action", "01",
                    LocalDate.of(2025, 3, 1), LocalDate.of(2025, 5, 31), "신규 리마크", 1);
            SaveTaskExecutionRequest request = createRequest(nodeMeasureId, List.of(item));

            NodeMeasure measure = buildMeasure(nodeMeasureId, MeasureLevelCode.IL2, ComMeasureStatusCode.START);
            given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(measure));
            given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId)).willReturn(List.of());
            given(measureTaskQueryPort.findMaxTrackingIdByNodeMeasureId(nodeMeasureId)).willReturn(Optional.empty());
            given(userBusinessRoleResolver.findRole(1L, null)).willReturn(Optional.of(Role.MEASURE_OWNER));

            taskExecutionSaveService.saveTasks(request);

            ArgumentCaptor<MeasureTask> captor = ArgumentCaptor.forClass(MeasureTask.class);
            verify(measureTaskCommandPort).save(captor.capture());
            MeasureTask saved = captor.getValue();
            assertThat(saved.getId()).isNull();
            assertThat(saved.getNodeMeasureId()).isEqualTo(nodeMeasureId);
            assertThat(saved.getIsActive()).isTrue();
            assertThat(saved.getAction()).isEqualTo("New Action");
            assertThat(saved.getRemarks()).isEqualTo("신규 리마크");

            verify(taskHistoryRecorder).recordHistory(any(), eq(measure), eq("1"), any());
        }
    }

    @Test
    @DisplayName("요청에 포함되지 않은 기존 Task는 isActive=false로 soft-delete되고 히스토리는 남기지 않는다")
    void saveTasks_notIncludedTask_isDeactivated_noHistory() {
        try (MockedStatic<ContextInfoUtil> ctx = Mockito.mockStatic(ContextInfoUtil.class)) {
            ctx.when(ContextInfoUtil::getContextMemberNoToString).thenReturn("1");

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
            given(userBusinessRoleResolver.findRole(1L, null)).willReturn(Optional.of(Role.MEASURE_OWNER));

            taskExecutionSaveService.saveTasks(request);

            ArgumentCaptor<MeasureTask> captor = ArgumentCaptor.forClass(MeasureTask.class);
            verify(measureTaskCommandPort, times(2)).save(captor.capture());

            MeasureTask deactivated = captor.getAllValues().stream()
                    .filter(t -> t.getId().equals(102L)).findFirst().orElseThrow();
            assertThat(deactivated.getIsActive()).isFalse();
            assertThat(deactivated.getUpdId()).isEqualTo("1");

            verify(taskHistoryRecorder, times(1)).recordHistory(any(), any(), any(), any());
        }
    }

    @Test
    @DisplayName("변경 없는 task도 recorder에 포함된다 (전량 캡처 정책)")
    void saveTasks_unchangedTask_isIncludedInSnapshot() {
        try (MockedStatic<ContextInfoUtil> ctx = Mockito.mockStatic(ContextInfoUtil.class)) {
            ctx.when(ContextInfoUtil::getContextMemberNoToString).thenReturn("1");

            Long nodeMeasureId = 1L;
            MeasureTask task1 = createTask(101L, 1, "Action A", "01",
                    LocalDate.of(2025, 1, 1), LocalDate.of(2025, 3, 31), null, null,
                    LocalDate.of(2025, 3, 31));
            MeasureTask task2 = createTask(102L, 2, "Action B", "01",
                    LocalDate.of(2025, 4, 1), LocalDate.of(2025, 6, 30), null, null,
                    LocalDate.of(2025, 6, 30));

            SaveTaskExecutionItemRequest item1 = createItemRequest(101L, "Action A 수정", "02",
                    LocalDate.of(2025, 1, 1), LocalDate.of(2025, 4, 10), null);
            SaveTaskExecutionItemRequest item2 = createItemRequest(102L, "Action B", "01",
                    LocalDate.of(2025, 4, 1), LocalDate.of(2025, 6, 30), null);
            SaveTaskExecutionRequest request = createRequest(nodeMeasureId, List.of(item1, item2));

            NodeMeasure measure = buildMeasure(nodeMeasureId, MeasureLevelCode.IL2, ComMeasureStatusCode.START);
            given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(measure));
            given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId))
                    .willReturn(List.of(task1, task2));
            given(userBusinessRoleResolver.findRole(1L, null)).willReturn(Optional.of(Role.MEASURE_OWNER));

            taskExecutionSaveService.saveTasks(request);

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
            SaveTaskExecutionItemRequest newItem = createItemRequestWithTrackingId(null, "New Action", "01",
                    LocalDate.of(2025, 4, 1), LocalDate.of(2025, 6, 30), null, 2);
            SaveTaskExecutionRequest request = createRequest(nodeMeasureId, List.of(newItem));

            NodeMeasure measure = buildMeasure(nodeMeasureId, businessId, MeasureLevelCode.IL3, ComMeasureStatusCode.START);
            given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(measure));
            given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId)).willReturn(List.of(existing));
            given(measureTaskQueryPort.findMaxTrackingIdByNodeMeasureId(nodeMeasureId)).willReturn(Optional.of(1));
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
            SaveTaskExecutionItemRequest newItem = createItemRequestWithTrackingId(null, "New Action", "01",
                    LocalDate.of(2025, 4, 1), LocalDate.of(2025, 6, 30), null, 2);
            SaveTaskExecutionRequest request = createRequest(nodeMeasureId, List.of(newItem));

            NodeMeasure measure = buildMeasure(nodeMeasureId, businessId, MeasureLevelCode.IL3, ComMeasureStatusCode.START);
            given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(measure));
            given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId)).willReturn(List.of(existing));
            given(measureTaskQueryPort.findMaxTrackingIdByNodeMeasureId(nodeMeasureId)).willReturn(Optional.of(1));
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
            SaveTaskExecutionItemRequest newItem = createItemRequestWithTrackingId(null, "New Action", "01",
                    LocalDate.of(2025, 4, 1), LocalDate.of(2025, 6, 30), null, 2);
            SaveTaskExecutionRequest request = createRequest(nodeMeasureId, List.of(newItem));

            NodeMeasure measure = buildMeasure(nodeMeasureId, businessId, MeasureLevelCode.IL2, ComMeasureStatusCode.START);
            given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(measure));
            given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId)).willReturn(List.of(existing));
            given(measureTaskQueryPort.findMaxTrackingIdByNodeMeasureId(nodeMeasureId)).willReturn(Optional.of(1));
            given(userBusinessRoleResolver.findRole(1L, businessId)).willReturn(Optional.of(Role.MEASURE_OWNER));

            taskExecutionSaveService.saveTasks(request);

            verify(taskHistoryRecorder).recordHistory(any(), eq(measure), eq("1"), any());
        }
    }

    // ===================== trackingId 검증 테스트 =====================

    @Test
    @DisplayName("신규 Task trackingId가 기존 max+1이면 INSERT 성공")
    void saveTasks_신규Task_trackingId_max더하기1_성공() {
        try (MockedStatic<ContextInfoUtil> ctx = Mockito.mockStatic(ContextInfoUtil.class)) {
            ctx.when(ContextInfoUtil::getContextMemberNoToString).thenReturn("1");

            Long nodeMeasureId = 1L;
            SaveTaskExecutionItemRequest newItem = createItemRequestWithTrackingId(null, "New Action", "01",
                    LocalDate.of(2025, 4, 1), LocalDate.of(2025, 6, 30), null, 4);
            SaveTaskExecutionRequest request = createRequest(nodeMeasureId, List.of(newItem));

            NodeMeasure measure = buildMeasure(nodeMeasureId, MeasureLevelCode.IL2, ComMeasureStatusCode.START);
            given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(measure));
            given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId)).willReturn(List.of());
            given(measureTaskQueryPort.findMaxTrackingIdByNodeMeasureId(nodeMeasureId)).willReturn(Optional.of(3));
            given(userBusinessRoleResolver.findRole(1L, null)).willReturn(Optional.of(Role.MEASURE_OWNER));

            taskExecutionSaveService.saveTasks(request);

            ArgumentCaptor<MeasureTask> captor = ArgumentCaptor.forClass(MeasureTask.class);
            verify(measureTaskCommandPort).save(captor.capture());
            assertThat(captor.getValue().getTrackingId()).isEqualTo(4);
        }
    }

    @Test
    @DisplayName("신규 Task trackingId가 기존 max+1이 아니면 INVALID_REQUEST 예외")
    void saveTasks_신규Task_trackingId_불일치_예외() {
        try (MockedStatic<ContextInfoUtil> ctx = Mockito.mockStatic(ContextInfoUtil.class)) {
            ctx.when(ContextInfoUtil::getContextMemberNoToString).thenReturn("1");

            Long nodeMeasureId = 1L;
            SaveTaskExecutionItemRequest newItem = createItemRequestWithTrackingId(null, "New Action", "01",
                    LocalDate.of(2025, 4, 1), LocalDate.of(2025, 6, 30), null, 5); // 정상값=4
            SaveTaskExecutionRequest request = createRequest(nodeMeasureId, List.of(newItem));

            NodeMeasure measure = buildMeasure(nodeMeasureId, MeasureLevelCode.IL2, ComMeasureStatusCode.START);
            given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(measure));
            given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId)).willReturn(List.of());
            given(measureTaskQueryPort.findMaxTrackingIdByNodeMeasureId(nodeMeasureId)).willReturn(Optional.of(3));
            given(userBusinessRoleResolver.findRole(1L, null)).willReturn(Optional.of(Role.MEASURE_OWNER));

            assertThatThrownBy(() -> taskExecutionSaveService.saveTasks(request))
                    .isInstanceOf(CustomApiException.class)
                    .satisfies(e -> assertThat(((CustomApiException) e).getErrorCode())
                            .isEqualTo(BaseErrorCode.INVALID_REQUEST));
        }
    }

    @Test
    @DisplayName("신규 Task trackingId가 null이면 INVALID_REQUEST 예외")
    void saveTasks_신규Task_trackingId_null_예외() {
        try (MockedStatic<ContextInfoUtil> ctx = Mockito.mockStatic(ContextInfoUtil.class)) {
            ctx.when(ContextInfoUtil::getContextMemberNoToString).thenReturn("1");

            Long nodeMeasureId = 1L;
            SaveTaskExecutionItemRequest newItem = createItemRequest(null, "New Action", "01",
                    LocalDate.of(2025, 4, 1), LocalDate.of(2025, 6, 30), null); // trackingId 미설정 = null
            SaveTaskExecutionRequest request = createRequest(nodeMeasureId, List.of(newItem));

            NodeMeasure measure = buildMeasure(nodeMeasureId, MeasureLevelCode.IL2, ComMeasureStatusCode.START);
            given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(measure));
            given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId)).willReturn(List.of());
            given(measureTaskQueryPort.findMaxTrackingIdByNodeMeasureId(nodeMeasureId)).willReturn(Optional.of(3));
            given(userBusinessRoleResolver.findRole(1L, null)).willReturn(Optional.of(Role.MEASURE_OWNER));

            assertThatThrownBy(() -> taskExecutionSaveService.saveTasks(request))
                    .isInstanceOf(CustomApiException.class)
                    .satisfies(e -> assertThat(((CustomApiException) e).getErrorCode())
                            .isEqualTo(BaseErrorCode.INVALID_REQUEST));
        }
    }

    @Test
    @DisplayName("기존 Task가 없을 때 신규 trackingId=1이면 성공")
    void saveTasks_기존Task_없을때_trackingId_1_성공() {
        try (MockedStatic<ContextInfoUtil> ctx = Mockito.mockStatic(ContextInfoUtil.class)) {
            ctx.when(ContextInfoUtil::getContextMemberNoToString).thenReturn("1");

            Long nodeMeasureId = 1L;
            SaveTaskExecutionItemRequest newItem = createItemRequestWithTrackingId(null, "First Action", "01",
                    LocalDate.of(2025, 1, 1), LocalDate.of(2025, 3, 31), null, 1);
            SaveTaskExecutionRequest request = createRequest(nodeMeasureId, List.of(newItem));

            NodeMeasure measure = buildMeasure(nodeMeasureId, MeasureLevelCode.IL2, ComMeasureStatusCode.START);
            given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(measure));
            given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId)).willReturn(List.of());
            given(measureTaskQueryPort.findMaxTrackingIdByNodeMeasureId(nodeMeasureId)).willReturn(Optional.empty());
            given(userBusinessRoleResolver.findRole(1L, null)).willReturn(Optional.of(Role.MEASURE_OWNER));

            taskExecutionSaveService.saveTasks(request);

            ArgumentCaptor<MeasureTask> captor = ArgumentCaptor.forClass(MeasureTask.class);
            verify(measureTaskCommandPort).save(captor.capture());
            assertThat(captor.getValue().getTrackingId()).isEqualTo(1);
        }
    }

    @Test
    @DisplayName("기존 Task가 없을 때 신규 trackingId가 1이 아니면 INVALID_REQUEST 예외")
    void saveTasks_기존Task_없을때_trackingId_1아님_예외() {
        try (MockedStatic<ContextInfoUtil> ctx = Mockito.mockStatic(ContextInfoUtil.class)) {
            ctx.when(ContextInfoUtil::getContextMemberNoToString).thenReturn("1");

            Long nodeMeasureId = 1L;
            SaveTaskExecutionItemRequest newItem = createItemRequestWithTrackingId(null, "First Action", "01",
                    LocalDate.of(2025, 1, 1), LocalDate.of(2025, 3, 31), null, 2); // 정상값=1
            SaveTaskExecutionRequest request = createRequest(nodeMeasureId, List.of(newItem));

            NodeMeasure measure = buildMeasure(nodeMeasureId, MeasureLevelCode.IL2, ComMeasureStatusCode.START);
            given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(measure));
            given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId)).willReturn(List.of());
            given(measureTaskQueryPort.findMaxTrackingIdByNodeMeasureId(nodeMeasureId)).willReturn(Optional.empty());
            given(userBusinessRoleResolver.findRole(1L, null)).willReturn(Optional.of(Role.MEASURE_OWNER));

            assertThatThrownBy(() -> taskExecutionSaveService.saveTasks(request))
                    .isInstanceOf(CustomApiException.class)
                    .satisfies(e -> assertThat(((CustomApiException) e).getErrorCode())
                            .isEqualTo(BaseErrorCode.INVALID_REQUEST));
        }
    }

    @Test
    @DisplayName("inactive Task 포함 전체 max 기준으로 trackingId 검증 - active max보다 높은 inactive max 기준 적용")
    void saveTasks_inactive포함_전체max_기준으로_trackingId_검증() {
        try (MockedStatic<ContextInfoUtil> ctx = Mockito.mockStatic(ContextInfoUtil.class)) {
            ctx.when(ContextInfoUtil::getContextMemberNoToString).thenReturn("1");

            Long nodeMeasureId = 1L;
            // active task는 trackingId=2만 존재하지만
            // DB 전체(inactive 포함) max는 5 → 신규 trackingId는 6이어야 함
            MeasureTask activeTask = createTask(101L, 2, "Active Action", "01",
                    LocalDate.of(2025, 1, 1), LocalDate.of(2025, 3, 31), null, null, null);

            SaveTaskExecutionItemRequest newItem = createItemRequestWithTrackingId(null, "New Action", "01",
                    LocalDate.of(2025, 4, 1), LocalDate.of(2025, 6, 30), null, 6);
            SaveTaskExecutionRequest request = createRequest(nodeMeasureId, List.of(newItem));

            NodeMeasure measure = buildMeasure(nodeMeasureId, MeasureLevelCode.IL2, ComMeasureStatusCode.START);
            given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(measure));
            given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId)).willReturn(List.of(activeTask));
            given(measureTaskQueryPort.findMaxTrackingIdByNodeMeasureId(nodeMeasureId)).willReturn(Optional.of(5));
            given(userBusinessRoleResolver.findRole(1L, null)).willReturn(Optional.of(Role.MEASURE_OWNER));

            taskExecutionSaveService.saveTasks(request);

            ArgumentCaptor<MeasureTask> captor = ArgumentCaptor.forClass(MeasureTask.class);
            verify(measureTaskCommandPort, times(2)).save(captor.capture()); // 신규 INSERT + 기존 active UPDATE
            MeasureTask inserted = captor.getAllValues().stream()
                    .filter(t -> t.getId() == null).findFirst().orElseThrow();
            assertThat(inserted.getTrackingId()).isEqualTo(6);
        }
    }

    @Test
    @DisplayName("inactive Task가 있을 때 active max 기준(5)으로 검증하면 trackingId=6 실패")
    void saveTasks_activeMax_기준으로_검증하면_틀린결과_확인() {
        try (MockedStatic<ContextInfoUtil> ctx = Mockito.mockStatic(ContextInfoUtil.class)) {
            ctx.when(ContextInfoUtil::getContextMemberNoToString).thenReturn("1");

            Long nodeMeasureId = 1L;
            // DB 전체 max=5, active max=2 → 신규가 trackingId=3으로 오면 DB 전체 기준으론 실패해야 함
            MeasureTask activeTask = createTask(101L, 2, "Active Action", "01",
                    LocalDate.of(2025, 1, 1), LocalDate.of(2025, 3, 31), null, null, null);

            SaveTaskExecutionItemRequest newItem = createItemRequestWithTrackingId(null, "New Action", "01",
                    LocalDate.of(2025, 4, 1), LocalDate.of(2025, 6, 30), null, 3); // active max 기준이면 통과지만 전체 max 기준이면 실패
            SaveTaskExecutionRequest request = createRequest(nodeMeasureId, List.of(newItem));

            NodeMeasure measure = buildMeasure(nodeMeasureId, MeasureLevelCode.IL2, ComMeasureStatusCode.START);
            given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(measure));
            given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId)).willReturn(List.of(activeTask));
            given(measureTaskQueryPort.findMaxTrackingIdByNodeMeasureId(nodeMeasureId)).willReturn(Optional.of(5));
            given(userBusinessRoleResolver.findRole(1L, null)).willReturn(Optional.of(Role.MEASURE_OWNER));

            assertThatThrownBy(() -> taskExecutionSaveService.saveTasks(request))
                    .isInstanceOf(CustomApiException.class)
                    .satisfies(e -> assertThat(((CustomApiException) e).getErrorCode())
                            .isEqualTo(BaseErrorCode.INVALID_REQUEST));
        }
    }

    @Test
    @DisplayName("신규 Task 여러 개가 순서대로 trackingId를 가지면 성공")
    void saveTasks_신규Task_여러개_순차trackingId_성공() {
        try (MockedStatic<ContextInfoUtil> ctx = Mockito.mockStatic(ContextInfoUtil.class)) {
            ctx.when(ContextInfoUtil::getContextMemberNoToString).thenReturn("1");

            Long nodeMeasureId = 1L;
            SaveTaskExecutionItemRequest item1 = createItemRequestWithTrackingId(null, "Action 3", "01",
                    LocalDate.of(2025, 3, 1), LocalDate.of(2025, 4, 30), null, 3);
            SaveTaskExecutionItemRequest item2 = createItemRequestWithTrackingId(null, "Action 4", "01",
                    LocalDate.of(2025, 5, 1), LocalDate.of(2025, 6, 30), null, 4);
            SaveTaskExecutionRequest request = createRequest(nodeMeasureId, List.of(item1, item2));

            NodeMeasure measure = buildMeasure(nodeMeasureId, MeasureLevelCode.IL2, ComMeasureStatusCode.START);
            given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(measure));
            given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId)).willReturn(List.of());
            given(measureTaskQueryPort.findMaxTrackingIdByNodeMeasureId(nodeMeasureId)).willReturn(Optional.of(2));
            given(userBusinessRoleResolver.findRole(1L, null)).willReturn(Optional.of(Role.MEASURE_OWNER));

            taskExecutionSaveService.saveTasks(request);

            verify(measureTaskCommandPort, times(2)).save(any());
        }
    }

    @Test
    @DisplayName("신규 Task 여러 개 중 두 번째 trackingId가 순서에 맞지 않으면 INVALID_REQUEST 예외")
    void saveTasks_신규Task_여러개_trackingId_순서오류_예외() {
        try (MockedStatic<ContextInfoUtil> ctx = Mockito.mockStatic(ContextInfoUtil.class)) {
            ctx.when(ContextInfoUtil::getContextMemberNoToString).thenReturn("1");

            Long nodeMeasureId = 1L;
            SaveTaskExecutionItemRequest item1 = createItemRequestWithTrackingId(null, "Action 3", "01",
                    LocalDate.of(2025, 3, 1), LocalDate.of(2025, 4, 30), null, 3);
            SaveTaskExecutionItemRequest item2 = createItemRequestWithTrackingId(null, "Action 5", "01",
                    LocalDate.of(2025, 5, 1), LocalDate.of(2025, 6, 30), null, 5); // 정상값=4
            SaveTaskExecutionRequest request = createRequest(nodeMeasureId, List.of(item1, item2));

            NodeMeasure measure = buildMeasure(nodeMeasureId, MeasureLevelCode.IL2, ComMeasureStatusCode.START);
            given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(measure));
            given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId)).willReturn(List.of());
            given(measureTaskQueryPort.findMaxTrackingIdByNodeMeasureId(nodeMeasureId)).willReturn(Optional.of(2));
            given(userBusinessRoleResolver.findRole(1L, null)).willReturn(Optional.of(Role.MEASURE_OWNER));

            assertThatThrownBy(() -> taskExecutionSaveService.saveTasks(request))
                    .isInstanceOf(CustomApiException.class)
                    .satisfies(e -> assertThat(((CustomApiException) e).getErrorCode())
                            .isEqualTo(BaseErrorCode.INVALID_REQUEST));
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

    private SaveTaskExecutionItemRequest createItemRequestWithTrackingId(Long id, String action, String statusCode,
            LocalDate actFcStartDate, LocalDate actFcEndDate, String remarks, Integer trackingId) {
        SaveTaskExecutionItemRequest req = createItemRequest(id, action, statusCode, actFcStartDate, actFcEndDate, remarks);
        setField(req, "trackingId", trackingId);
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
