package com.lge.winx.biz.measure.nodemeasure.application.component;

import com.lge.winx.biz.measure.measurelog.application.component.MeasureHistoryVersionResolver;
import com.lge.winx.biz.measure.measurelog.application.dto.SaveTaskHistoryRequest;
import com.lge.winx.biz.measure.measurelog.application.port.TaskHistoryLogSaveUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.dto.TaskUpdateSnapshotResult;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class NodeMeasureTaskHistoryRecorder {

    private final TaskHistoryLogSaveUseCase taskHistoryLogSaveUseCase;
    private final MeasureHistoryVersionResolver measureHistoryVersionResolver;

    /**
     * is_active=true인 모든 task를 version 단위로 전량 캡처한다.
     * 스냅샷 간 실질 변경이 없으면 기록하지 않는다.
     * 기록 시 변경되지 않은 task도 함께 저장하며, is_changed_* 플래그로 변경 여부를 표시한다.
     * is_active=false로 soft-delete된 task는 newTaskByTrackingId에 포함되지 않으므로 캡처 대상에서 제외된다.
     * version=0(초기 스냅샷)인 경우 모든 is_changed_*를 false로 저장한다.
     */
    public void recordHistory(TaskUpdateSnapshotResult snapshots, NodeMeasure measure, String userId, LocalDateTime now) {
        if (snapshots == null || snapshots.getMeasureId() == null) {
            log.info("[measure-capture] TASK HISTORY SKIP reason=snapshotOrMeasureIdNull");
            return;
        }
        Long measureId = snapshots.getMeasureId();
        Map<Integer, MeasureTask> oldMap = snapshots.getOldTaskByTrackingId();
        Map<Integer, MeasureTask> newMap = snapshots.getNewTaskByTrackingId();
        int oldSize = oldMap != null ? oldMap.size() : 0;
        int newSize = newMap != null ? newMap.size() : 0;
        boolean hasDiff = snapshots.hasTaskChanges();
        log.info(
                "[measure-capture] TASK HISTORY measureId={} requesterId={} hasSnapshotDiff={} beforeSnapshotKeys={} afterSnapshotKeys={}",
                measureId,
                userId,
                hasDiff,
                sortedTrackingIds(oldMap),
                sortedTrackingIds(newMap));
        if (!hasDiff) {
            log.info(
                    "[measure-capture] TASK HISTORY SKIP reason=noSnapshotDiff measureId={} requesterId={} beforeKeyCount={} afterKeyCount={}",
                    measureId,
                    userId,
                    oldSize,
                    newSize);
            return;
        }
        if (newMap == null || newMap.isEmpty()) {
            log.info(
                    "[measure-capture] TASK HISTORY SKIP reason=afterSnapshotEmpty measureId={} requesterId={} beforeKeyCount={}",
                    measureId,
                    userId,
                    oldSize);
            return;
        }
        int version = measureHistoryVersionResolver.nextTaskVersion(measureId);
        log.info(
                "[measure-capture] TASK HISTORY WRITE start measureId={} requesterId={} version={} historyRowCount={} trackingIds={}",
                measureId,
                userId,
                version,
                newMap.size(),
                sortedTrackingIds(newMap));
        for (Map.Entry<Integer, MeasureTask> e : newMap.entrySet()) {
            MeasureTask newTask = e.getValue();
            if (newTask == null) {
                continue;
            }
            MeasureTask oldTask = snapshots.getOldTaskByTrackingId().get(e.getKey());
            // version=0: 초기 스냅샷이므로 is_changed=false 강제 → baseline을 newTask 자신으로 설정
            MeasureTask baseline = (version == 0) ? newTask
                    : (oldTask != null ? oldTask : toEmptyBaseline(newTask));
            SaveTaskHistoryRequest historyRequest = toHistoryRequest(newTask);
            taskHistoryLogSaveUseCase.saveTaskHistoryAndLog(
                    baseline, historyRequest, measure, newTask.getDiffEndDay(), userId, now, version);
        }
        log.info(
                "[measure-capture] TASK HISTORY WRITE done measureId={} requesterId={} version={} persistedRows={}",
                measureId,
                userId,
                version,
                newMap.size());
    }

    private static String sortedTrackingIds(Map<Integer, MeasureTask> map) {
        if (map == null || map.isEmpty()) {
            return "[]";
        }
        return map.keySet().stream().sorted().map(String::valueOf).collect(Collectors.joining(",", "[", "]"));
    }

    private SaveTaskHistoryRequest toHistoryRequest(MeasureTask task) {
        return SaveTaskHistoryRequest.builder()
                .action(task.getAction())
                .taskStatusCode(task.getTaskStatusCode())
                .startDate(task.getStartDate())
                .endDate(task.getEndDate())
                .planStartDate(task.getPlanStartDate())
                .planEndDate(task.getPlanEndDate())
                .remarks(task.getRemarks())
                .build();
    }

    private MeasureTask toEmptyBaseline(MeasureTask newTask) {
        MeasureTask baseline = new MeasureTask();
        baseline.setId(newTask.getId());
        baseline.setNodeMeasureId(newTask.getNodeMeasureId());
        baseline.setTrackingId(newTask.getTrackingId());
        baseline.setIsActive(newTask.getIsActive());
        return baseline;
    }
}

