package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.account.access.application.UserBusinessRoleResolver;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveTaskExecutionItemRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveTaskExecutionRequest;
import com.lge.winx.biz.measure.nodemeasure.application.component.MeasureTaskSnapshotUtil;
import com.lge.winx.biz.measure.nodemeasure.application.component.NodeMeasureTaskHistoryRecorder;
import com.lge.winx.biz.measure.nodemeasure.application.dto.TaskUpdateSnapshotResult;
import com.lge.winx.biz.measure.nodemeasure.application.port.TaskExecutionSaveUseCase;
import com.lge.winx.biz.measure.nodemeasure.domain.MeasureTaskTrackingPolicy;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.common.enums.ComTaskStatusCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Task 실행 저장 후 before/after 스냅샷으로 이력을 남긴다.
 * 스냅샷 간 실질 변경이 없으면 {@link NodeMeasureTaskHistoryRecorder}는 기록하지 않는다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class TaskExecutionSaveService implements TaskExecutionSaveUseCase {

    private final MeasureTaskQueryPort measureTaskQueryPort;
    private final MeasureTaskCommandPort measureTaskCommandPort;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final NodeMeasureTaskHistoryRecorder taskHistoryRecorder;
    private final UserBusinessRoleResolver userBusinessRoleResolver;

    @Override
    public void saveTasks(SaveTaskExecutionRequest request) {
        Long nodeMeasureId = request.getNodeMeasureId();
        String userId = ContextInfoUtil.getContextMemberNoToString();

        int taskSize = request.getTasks() != null ? request.getTasks().size() : 0;
        log.info("saveExecutionTasks request: requesterId={}, nodeMeasureId={}, taskSize={}", userId, nodeMeasureId,
                taskSize);

        LocalDateTime now = AppClock.nowDateTime();

        // 1. Measure 조회 + 레벨(IL2 이상) / 상태(START) 검증
        NodeMeasure measure = nodeMeasureQueryPort.findById(nodeMeasureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND, "id: " + nodeMeasureId));

        MeasureLevelCode levelCode = MeasureLevelCode.fromCode(measure.getMeasureLevelCode());
        if (levelCode.getCode().compareTo(MeasureLevelCode.IL2.getCode()) < 0) {
            throw new CustomApiException(BaseErrorCode.MEASURE_STATUS_INVALID);
        }

        if (!ComMeasureStatusCode.START.getCode().equals(measure.getMeasureStatusCode())) {
            throw new CustomApiException(BaseErrorCode.MEASURE_STATUS_INVALID);
        }

        // 3. 저장 전 활성 Task 스냅샷 캡처 (Before)
        List<MeasureTask> activeBefore = measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId);
        Map<Integer, MeasureTask> oldByTrackingId = MeasureTaskSnapshotUtil.mapByTrackingId(activeBefore);
        Map<Long, MeasureTask> taskMap = activeBefore.stream()
                .collect(Collectors.toMap(MeasureTask::getId, t -> t));

        log.info(
                "[measure-capture] TASK BEFORE source=executionSave measureId={} requesterId={} dbActiveCount={} snapshotMapSize={} trackingIds={}",
                nodeMeasureId,
                userId,
                activeBefore.size(),
                oldByTrackingId.size(),
                sortedTrackingKeyString(oldByTrackingId.keySet().stream()));

        // 2. 권한 검증 (BOARD_COACH 불가 / IL3 이상은 ADMIN·PMO만 INSERT·DELETE 가능)
        Role role = userBusinessRoleResolver.findRole(Long.parseLong(userId), measure.getNodeBusinessId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_EDIT_ACCESS_DENIED));

        if (role == Role.BOARD_COACH) {
            throw new CustomApiException(BaseErrorCode.MEASURE_EDIT_ACCESS_DENIED);
        }

        if (levelCode.getCode().compareTo(MeasureLevelCode.IL3.getCode()) >= 0) {

            if (role != Role.ADMIN && role != Role.PMO) {
                boolean hasInsert = request.getTasks().stream()
                        .anyMatch(item -> item.getId() == null);
                if (hasInsert) {
                    throw new CustomApiException(BaseErrorCode.MEASURE_EDIT_ACCESS_DENIED);
                }
                Set<Long> requestIds = request.getTasks().stream()
                        .map(SaveTaskExecutionItemRequest::getId)
                        .collect(Collectors.toSet());
                boolean hasDelete = taskMap.keySet().stream()
                        .anyMatch(id -> !requestIds.contains(id));
                if (hasDelete) {
                    throw new CustomApiException(BaseErrorCode.MEASURE_EDIT_ACCESS_DENIED);
                }
            }
        }

        int expectedNextTrackingId = MeasureTaskTrackingPolicy.nextTrackingId(
                measureTaskQueryPort.findMaxTrackingIdByNodeMeasureId(nodeMeasureId));

        // 4. 요청 항목 처리
        for (SaveTaskExecutionItemRequest item : request.getTasks()) {
            ComTaskStatusCode.fromCode(item.getTaskStatusCode());
            MeasureTask task;
            if (item.getId() == null) {
                validateNewTaskTrackingId(item.getTrackingId(), expectedNextTrackingId);
                expectedNextTrackingId++;
                task = createNewTask(nodeMeasureId, item, userId, now);
            } else {
                task = getValidTask(taskMap, item.getId());
            }
            processTaskExecution(task, measure, item, userId, now);
        }

        // 요청에 포함되지 않은 기존 활성 Task는 soft-delete (isActive = false)
        // soft-delete된 task는 after 스냅샷에 포함되지 않으므로 히스토리가 남지 않는다
        Set<Long> requestTaskIds = request.getTasks().stream()
                .map(SaveTaskExecutionItemRequest::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        taskMap.values().stream()
                .filter(task -> !requestTaskIds.contains(task.getId()))
                .forEach(task -> {
                    task.setIsActive(false);
                    task.setUpdId(userId);
                    task.setUpdDtm(now);
                    measureTaskCommandPort.save(task);
                });

        // 5. 저장 후 활성 Task 스냅샷 캡처 (After)
        List<MeasureTask> activeAfter = measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId);
        Map<Integer, MeasureTask> newByTrackingId = MeasureTaskSnapshotUtil.mapByTrackingId(activeAfter);

        TaskUpdateSnapshotResult snapshots = TaskUpdateSnapshotResult.builder()
                .measureId(nodeMeasureId)
                .oldTaskByTrackingId(oldByTrackingId)
                .newTaskByTrackingId(newByTrackingId)
                .build();

        log.info(
                "[measure-capture] TASK AFTER source=executionSave measureId={} requesterId={} dbActiveCount={} snapshotMapSize={} trackingIds={} hasSnapshotDiff={}",
                nodeMeasureId,
                userId,
                activeAfter.size(),
                newByTrackingId.size(),
                sortedTrackingKeyString(newByTrackingId.keySet().stream()),
                snapshots.hasTaskChanges());

        // 6. NodeMeasureTaskHistoryRecorder.recordHistory() → Before/After 비교 후 변경분만 이력 저장
        taskHistoryRecorder.recordHistory(snapshots, measure, userId, now);
    }

    private static String sortedTrackingKeyString(Stream<Integer> keys) {
        return keys.filter(Objects::nonNull).sorted().map(String::valueOf).collect(Collectors.joining(",", "[", "]"));
    }

    private void processTaskExecution(
            MeasureTask task,
            NodeMeasure measure,
            SaveTaskExecutionItemRequest item,
            String userId,
            LocalDateTime now) {
        Integer diffEndDay = calcDiffEndDay(task.getPlanEndDate(), item.getActFcEndDate());
        applyTaskUpdate(task, item, diffEndDay, userId, now);
        measureTaskCommandPort.save(task);
    }

    /** 신규 Task의 trackingId가 기존 최대값 + 1 인지 검증. */
    private void validateNewTaskTrackingId(Integer requestTrackingId, int expectedTrackingId) {
        if (!Integer.valueOf(expectedTrackingId).equals(requestTrackingId)) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST,
                    "trackingId must be " + expectedTrackingId + " but was " + requestTrackingId);
        }
    }

    /** 요청 ID에 해당하는 활성 Task 반환. 없으면 예외. */
    private MeasureTask getValidTask(Map<Long, MeasureTask> taskMap, Long id) {
        MeasureTask task = taskMap.get(id);
        if (task == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
        return task;
    }

    /** id 없이 신규 Task 생성 (INSERT용 빈 엔티티). */
    private MeasureTask createNewTask(Long nodeMeasureId, SaveTaskExecutionItemRequest item, String userId,
            LocalDateTime now) {
        MeasureTask task = new MeasureTask();
        task.setNodeMeasureId(nodeMeasureId);
        task.setIsActive(true);
        task.setAction(item.getAction());
        task.setTaskStatusCode(item.getTaskStatusCode());
        task.setStartDate(item.getActFcStartDate());
        task.setEndDate(item.getActFcEndDate());
        task.setDiffEndDay(0);
        task.setTrackingId(item.getTrackingId());
        task.setRemarks(item.getRemarks());
        task.setRegId(userId);
        task.setRegDtm(now);
        return task;
    }

    /** act/fc 종료일과 plan 종료일 사이의 일수 차이 계산. planEndDate 또는 날짜가 없으면 null. */
    private Integer calcDiffEndDay(LocalDate planEndDate, LocalDate actFcEndDate) {
        if (actFcEndDate != null && planEndDate != null) {
            return (int) ChronoUnit.DAYS.between(planEndDate, actFcEndDate);
        }
        return null;
    }

    /** Task 필드를 요청 값으로 업데이트. */
    private void applyTaskUpdate(
            MeasureTask task,
            SaveTaskExecutionItemRequest item,
            Integer diffEndDay,
            String userId,
            LocalDateTime now) {
        task.setAction(item.getAction());
        task.setTaskStatusCode(item.getTaskStatusCode());
        task.setStartDate(item.getActFcStartDate());
        task.setEndDate(item.getActFcEndDate());
        task.setDiffEndDay(diffEndDay);
        task.setRemarks(item.getRemarks());
//        task.setTrackingId(item.getTrackingId());  저장된 trackingId 변경 불가
        task.setUpdId(userId);
        task.setUpdDtm(now);
    }
}
