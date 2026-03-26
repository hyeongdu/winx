package com.lge.winx.biz.measure.nodemeasure.application.component;

import com.lge.winx.biz.measure.nodemeasure.application.dto.TaskPlanDateChangeDto;
import com.lge.winx.biz.measure.nodemeasure.application.dto.TaskUpdateSnapshotResult;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskQueryPort;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NodeMeasureTaskSnapshotUpdater {

    private final MeasureTaskQueryPort measureTaskQueryPort;
    private final MeasureTaskCommandPort measureTaskCommandPort;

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

    private void applyTaskChange(Long measureId, TaskPlanDateChangeDto change, String userId, LocalDateTime now) {
        if (change == null || change.getCurrent() == null || change.getCurrent().getTrackingId() == null) {
            return;
        }

        Integer trackingId = change.getCurrent().getTrackingId();
        Optional<MeasureTask> taskOpt = measureTaskQueryPort
                .findActiveByNodeMeasureIdAndTrackingId(measureId, trackingId);

        if (taskOpt.isEmpty()) {
            MeasureTask newTask = new MeasureTask();
            newTask.setNodeMeasureId(measureId);
            newTask.setTrackingId(trackingId);
            newTask.setPlanStartDate(change.getCurrent().getStartDate());
            newTask.setPlanEndDate(change.getCurrent().getEndDate());
            newTask.setAction(change.getCurrent().getAction());
            newTask.setIsActive(true);
            newTask.setRegId(userId);
            newTask.setRegDtm(now);
            measureTaskCommandPort.save(newTask);
            return;
        }

        MeasureTask task = taskOpt.get();
        task.setAction(change.getCurrent().getAction());
        task.setPlanStartDate(change.getCurrent().getStartDate());
        task.setPlanEndDate(change.getCurrent().getEndDate());
        task.setUpdId(userId);
        task.setUpdDtm(now);
        measureTaskCommandPort.save(task);
    }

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

