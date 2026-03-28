package com.lge.winx.biz.measure.nodemeasure.application.component;

import com.lge.winx.biz.measure.nodemeasure.application.dto.TaskPlanDateChangeDto;
import com.lge.winx.biz.measure.nodemeasure.application.dto.TaskUpdateSnapshotResult;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskQueryPort;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.lge.winx.common.enums.ComTaskStatusCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 플랜에서 넘어온 Task 계획일 변경을 반영하고, 히스토리용 이전/이후 스냅샷을 만들기 위한 상태를 수집한다.
 */
@Component
@RequiredArgsConstructor
public class NodeMeasureTaskSnapshotUpdater {

    private final MeasureTaskQueryPort measureTaskQueryPort;
    private final MeasureTaskCommandPort measureTaskCommandPort;

    /**
     * 변경 건마다 DB에 반영한 뒤, 반영 전·후의 활성 Task 목록을 trackingId 맵으로 담아 반환한다.
     * 히스토리 기록기에서 old/new 비교에 사용한다.
     */
    public TaskUpdateSnapshotResult updateTask(Long measureId, Map<Long, TaskPlanDateChangeDto> changes,
            String userId, LocalDateTime now) {
        if (changes == null || changes.isEmpty()) {
            return TaskUpdateSnapshotResult.builder()
                    .measureId(measureId)
                    .oldTaskByTrackingId(Map.of())
                    .newTaskByTrackingId(Map.of())
                    .build();
        }

        Map<Integer, MeasureTask> oldTaskByTrackingId = toTrackingIdMap(
                measureTaskQueryPort.findActiveByNodeMeasureId(measureId));
        for (TaskPlanDateChangeDto change : changes.values()) {
            applyTaskChange(measureId, change, userId, now);
        }
        Map<Integer, MeasureTask> newTaskByTrackingId = toTrackingIdMap(
                measureTaskQueryPort.findActiveByNodeMeasureId(measureId));
        return TaskUpdateSnapshotResult.builder()
                .measureId(measureId)
                .oldTaskByTrackingId(oldTaskByTrackingId)
                .newTaskByTrackingId(newTaskByTrackingId)
                .build();
    }

    /**
     * 요청의 {@code current.trackingId}로 활성 Task를 조회한다.
     * 없으면 신규 행을 insert하고, 있으면 계획일·액션 등을 update한다.
     */
    private void applyTaskChange(Long measureId, TaskPlanDateChangeDto change, String userId, LocalDateTime now) {
        if (change == null || change.getCurrent() == null || change.getCurrent().getTrackingId() == null) {
            return;
        }

        Integer trackingId = change.getCurrent().getTrackingId();
        Optional<MeasureTask> taskOpt = measureTaskQueryPort
                .findActiveByNodeMeasureIdAndTrackingId(measureId, trackingId);

        // INSERT: 동일 measureId + trackingId 활성 행이 없을 때만 신규 Task 생성
        if (taskOpt.isEmpty()) {
            MeasureTask newTask = new MeasureTask();
            newTask.setNodeMeasureId(measureId);
            newTask.setTrackingId(trackingId);
            newTask.setPlanStartDate(change.getCurrent().getStartDate());
            newTask.setPlanEndDate(change.getCurrent().getEndDate());
            newTask.setStartDate(change.getCurrent().getStartDate());
            newTask.setEndDate(change.getCurrent().getEndDate());
            newTask.setDiffEndDay(0);
            newTask.setAction(change.getCurrent().getAction());
            newTask.setTaskStatusCode(ComTaskStatusCode.STARTED.getCode());
            newTask.setIsActive(true);
            newTask.setRegId(userId);
            newTask.setRegDtm(now);
            measureTaskCommandPort.save(newTask);
            return;
        }

        // UPDATE: 기존 활성 Task가 있으면 계획일·액션 갱신 및 diffEndDay 재계산
        MeasureTask task = taskOpt.get();
        task.setAction(change.getCurrent().getAction());
        task.setPlanStartDate(change.getCurrent().getStartDate());
        task.setPlanEndDate(change.getCurrent().getEndDate());
        task.setDiffEndDay(calcDiffEndDay(change.getCurrent().getEndDate(), task.getEndDate()));
        task.setUpdId(userId);
        task.setUpdDtm(now);
        measureTaskCommandPort.save(task);
    }

    private Integer calcDiffEndDay(LocalDate planEndDate, LocalDate actFcEndDate) {
        if (planEndDate != null && actFcEndDate != null) {
            return (int) ChronoUnit.DAYS.between(planEndDate, actFcEndDate);
        }
        return null;
    }

    /**
     * 활성 Task 목록을 {@code trackingId} → {@link MeasureTask} 맵으로 만든다.
     * 동일 trackingId가 여러 개면 나중 항목이 앞을 덮어쓴다.
     */
    private Map<Integer, MeasureTask> toTrackingIdMap(List<MeasureTask> tasks) {
        Map<Integer, MeasureTask> map = new LinkedHashMap<>();
        if (tasks == null) {
            return map;
        }
        for (MeasureTask task : tasks) {
            if (task != null && task.getTrackingId() != null) {
                map.put(task.getTrackingId(), task);
            }
        }
        return map;
    }
}

