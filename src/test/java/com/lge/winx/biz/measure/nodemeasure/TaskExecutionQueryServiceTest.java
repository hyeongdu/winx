package com.lge.winx.biz.measure.nodemeasure;

import com.lge.winx.biz.measure.nodemeasure.api.dto.response.TaskExecutionItemResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.TaskHistoryItemResponse;
import com.lge.winx.biz.measure.nodemeasure.application.TaskExecutionHistoryService;
import com.lge.winx.biz.measure.nodemeasure.application.TaskExecutionQueryService;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureSecurityContentAccessEnsureUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTaskHistory;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskHistoryQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.doNothing;

@ExtendWith(MockitoExtension.class)
class TaskExecutionQueryServiceTest {

        // ===================== TaskExecutionQueryService 테스트 =====================

        @Nested
        @DisplayName("실행 Task 목록 조회 (getTasks)")
        class GetTasksTest {

                @Mock
                private MeasureTaskQueryPort measureTaskQueryPort;

                @Mock
                private NodeMeasureQueryPort nodeMeasureQueryPort;

                @Mock
                private MeasureSecurityContentAccessEnsureUseCase measureSecurityContentAccessEnsureUseCase;

                @InjectMocks
                private TaskExecutionQueryService taskExecutionQueryService;

                private void stubMeasureAccess(Long nodeMeasureId) {
                        NodeMeasure m = new NodeMeasure();
                        m.setId(nodeMeasureId);
                        m.setNodeBusinessId(100L);
                        given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(m));
                        doNothing()
                                .when(measureSecurityContentAccessEnsureUseCase)
                                .ensureCurrentUserMayViewMeasureData(anyLong(), anyLong());
                }

                @Test
                @DisplayName("Act/FC 날짜와 Plan 날짜가 task에서 정상 조합되어야 한다")
                void getTasks_success() {
                        // given
                        Long nodeMeasureId = 1L;
                        stubMeasureAccess(nodeMeasureId);

                        MeasureTask task1 = createTask(101L, 1, "Action Plan A", "01",
                                        LocalDate.of(2025, 1, 1), LocalDate.of(2025, 3, 31), -5, "이슈 없음",
                                        LocalDate.of(2025, 1, 1), LocalDate.of(2025, 4, 5));
                        MeasureTask task2 = createTask(102L, 2, "Action Plan B", "02",
                                        LocalDate.of(2025, 4, 1), LocalDate.of(2025, 6, 30), 3, null,
                                        LocalDate.of(2025, 4, 1), LocalDate.of(2025, 6, 27));

                        given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId))
                                        .willReturn(List.of(task1, task2));

                        // when
                        List<TaskExecutionItemResponse> result = taskExecutionQueryService.getTasks(nodeMeasureId).getTasks();

                        // then
                        assertThat(result).hasSize(2);

                        TaskExecutionItemResponse first = result.get(0);
                        assertThat(first.getId()).isEqualTo(101L);
                        assertThat(first.getTrackingId()).isEqualTo(1);
                        assertThat(first.getAction()).isEqualTo("Action Plan A");
                        assertThat(first.getTaskStatus()).isNotNull();
                        assertThat(first.getTaskStatus().getCode()).isEqualTo("01");
                        assertThat(first.getTaskStatus().getName()).isEqualTo("시작 전");
                        assertThat(first.getPlanStartDate()).isEqualTo(LocalDate.of(2025, 1, 1));
                        assertThat(first.getPlanEndDate()).isEqualTo(LocalDate.of(2025, 4, 5));
                        assertThat(first.getActFcStartDate()).isEqualTo(LocalDate.of(2025, 1, 1));
                        assertThat(first.getActFcEndDate()).isEqualTo(LocalDate.of(2025, 3, 31));
                        assertThat(first.getDiffEndDay()).isEqualTo(-5);
                }

                @Test
                @DisplayName("Task의 Plan 날짜가 null이면 Plan 날짜는 null을 반환해야 한다")
                void getTasks_noPlan_returnsNullPlanDates() {
                        // given
                        Long nodeMeasureId = 1L;
                        stubMeasureAccess(nodeMeasureId);

                        MeasureTask task = createTask(101L, 1, "Action Plan A", "02",
                                        LocalDate.of(2025, 1, 1), LocalDate.of(2025, 3, 31), null, null,
                                        null, null);

                        given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId))
                                        .willReturn(List.of(task));

                        // when
                        List<TaskExecutionItemResponse> result = taskExecutionQueryService.getTasks(nodeMeasureId).getTasks();

                        // then
                        assertThat(result).hasSize(1);
                        assertThat(result.get(0).getPlanStartDate()).isNull();
                        assertThat(result.get(0).getPlanEndDate()).isNull();
                }

                @Test
                @DisplayName("Task가 없으면 빈 리스트를 반환해야 한다")
                void getTasks_emptyTasks_returnsEmptyList() {
                        // given
                        Long nodeMeasureId = 99L;
                        stubMeasureAccess(nodeMeasureId);

                        given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId))
                                        .willReturn(List.of());

                        // when
                        List<TaskExecutionItemResponse> result = taskExecutionQueryService.getTasks(nodeMeasureId).getTasks();

                        // then
                        assertThat(result).isEmpty();
                }
        }

        // ===================== TaskExecutionHistoryService 테스트 =====================

        @Nested
        @DisplayName("Task 수정 이력 조회 (getTaskHistory)")
        class GetTaskHistoryTest {

                @Mock
                private MeasureTaskQueryPort measureTaskQueryPort;

                @Mock
                private MeasureTaskHistoryQueryPort measureTaskHistoryQueryPort;

                @Mock
                private NodeMeasureQueryPort nodeMeasureQueryPort;

                @Mock
                private MeasureSecurityContentAccessEnsureUseCase measureSecurityContentAccessEnsureUseCase;

                @InjectMocks
                private TaskExecutionHistoryService taskExecutionHistoryService;

                private void stubMeasureAccess(Long nodeMeasureId) {
                        NodeMeasure m = new NodeMeasure();
                        m.setId(nodeMeasureId);
                        m.setNodeBusinessId(100L);
                        given(nodeMeasureQueryPort.findById(nodeMeasureId)).willReturn(Optional.of(m));
                        doNothing()
                                .when(measureSecurityContentAccessEnsureUseCase)
                                .ensureCurrentUserMayViewMeasureData(anyLong(), anyLong());
                }

                @Test
                @DisplayName("이력 목록이 페이징으로 반환되고 Plan 날짜가 포함되어야 한다")
                void getTaskHistory_success() {
                        // given
                        Long nodeMeasureId = 1L;
                        stubMeasureAccess(nodeMeasureId);
                        PageRequest pageable = PageRequest.of(0, 10);

                        MeasureTask task1 = createTask(101L, 1, null, null, null, null, null, null, null, null);
                        MeasureTask task2 = createTask(102L, 2, null, null, null, null, null, null, null, null);

                        MeasureTaskHistory history1 = createHistory(1, 1, "Action A", "02",
                                        LocalDate.of(2025, 1, 1), LocalDate.of(2025, 3, 31),
                                        LocalDate.of(2025, 1, 1), LocalDate.of(2025, 4, 5),
                                        LocalDateTime.of(2025, 5, 10, 9, 0), "user01");
                        MeasureTaskHistory history2 = createHistory(2, 1, "Action A (수정)", "03",
                                        LocalDate.of(2025, 1, 1), LocalDate.of(2025, 4, 30),
                                        LocalDate.of(2025, 1, 1), LocalDate.of(2025, 4, 5),
                                        LocalDateTime.of(2025, 5, 15, 14, 30), "user01");

                        given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId))
                                        .willReturn(List.of(task1, task2));
                        given(measureTaskHistoryQueryPort.findChangedByMeasureTaskIds(eq(List.of(101L, 102L)), any()))
                                        .willReturn(new PageImpl<>(List.of(history1, history2), pageable, 2));

                        // when
                        Page<TaskHistoryItemResponse> result = taskExecutionHistoryService.getTaskHistory(nodeMeasureId,
                                        pageable);

                        // then
                        assertThat(result.getTotalElements()).isEqualTo(2);
                        assertThat(result.getContent()).hasSize(2);

                        TaskHistoryItemResponse first = result.getContent().get(0);
                        assertThat(first.getVersion()).isEqualTo(1);
                        assertThat(first.getTrackingId()).isEqualTo(1);
                        assertThat(first.getTaskStatus()).isNotNull();
                        assertThat(first.getTaskStatus().getCode()).isEqualTo("02");
                        assertThat(first.getTaskStatus().getName()).isEqualTo("진행 중");
                        assertThat(first.getPlanStartDate()).isEqualTo(LocalDate.of(2025, 1, 1));
                        assertThat(first.getPlanEndDate()).isEqualTo(LocalDate.of(2025, 4, 5));
                        assertThat(first.getModifiedBy()).isEqualTo("user01");
                }

                @Test
                @DisplayName("Task가 없으면 빈 페이지를 반환해야 한다")
                void getTaskHistory_noTasks_returnsEmptyPage() {
                        // given
                        Long nodeMeasureId = 99L;
                        stubMeasureAccess(nodeMeasureId);
                        PageRequest pageable = PageRequest.of(0, 10);

                        given(measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId))
                                        .willReturn(List.of());

                        // when
                        Page<TaskHistoryItemResponse> result = taskExecutionHistoryService.getTaskHistory(nodeMeasureId,
                                        pageable);

                        // then
                        assertThat(result.getTotalElements()).isZero();
                        assertThat(result.getContent()).isEmpty();
                }
        }

        // ===================== 픽스처 헬퍼 메서드 =====================

        private MeasureTask createTask(Long id, Integer trackingId, String action, String statusCode,
                        LocalDate startDate, LocalDate endDate,
                        Integer diffEndDay, String remarks,
                        LocalDate planStartDate, LocalDate planEndDate) {
                MeasureTask task = new MeasureTask();
                task.setId(id);
                task.setTrackingId(trackingId);
                task.setAction(action);
                task.setTaskStatusCode(statusCode);
                task.setStartDate(startDate);
                task.setEndDate(endDate);
                task.setDiffEndDay(diffEndDay);
                task.setRemarks(remarks);
                task.setPlanStartDate(planStartDate);
                task.setPlanEndDate(planEndDate);
                return task;
        }

        private MeasureTaskHistory createHistory(Integer version, Integer trackingId, String action,
                        String statusCode, LocalDate startDate, LocalDate endDate,
                        LocalDate planStartDate, LocalDate planEndDate,
                        LocalDateTime regDtm, String regId) {
                MeasureTaskHistory history = new MeasureTaskHistory();
                history.setVersion(version);
                history.setTrackingId(trackingId);
                history.setAction(action);
                history.setTaskStatusCode(statusCode);
                history.setStartDate(startDate);
                history.setEndDate(endDate);
                history.setPlanStartDate(planStartDate);
                history.setPlanEndDate(planEndDate);
                history.setRegDtm(regDtm);
                history.setRegId(regId);
                history.setIsChanged(true);
                return history;
        }
}
