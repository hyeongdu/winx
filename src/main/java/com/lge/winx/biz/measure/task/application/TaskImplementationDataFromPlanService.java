package com.lge.winx.biz.measure.task.application;

import com.lge.winx.biz.measure.nodemeasure.application.component.MeasureTaskSnapshotUtil;
import com.lge.winx.biz.measure.nodemeasure.application.component.NodeMeasureTaskHistoryRecorder;
import com.lge.winx.biz.measure.nodemeasure.application.dto.TaskUpdateSnapshotResult;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTaskPlan;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskPlanQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.measure.task.application.port.TaskImplementationDataFromPlanUseCase;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.lge.winx.common.enums.ComTaskStatusCode.NOT_STARTED;

/**
 * 01→02 PLAN 승인 완료 시 task_plan → measure_task 반영 후,
 * {@link NodeMeasureTaskHistoryRecorder}로 <b>한 번에</b> before/after 스냅샷을 잡아 task_history·measure_log를 남긴다.
 * (예전처럼 plan 행마다 task_history를 직접 INSERT 하지 않는다.)
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class TaskImplementationDataFromPlanService implements TaskImplementationDataFromPlanUseCase {

    private final MeasureTaskPlanQueryPort measureTaskPlanQueryPort;
    private final MeasureTaskCommandPort measureTaskCommandPort;
    private final MeasureTaskQueryPort measureTaskQueryPort;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final NodeMeasureTaskHistoryRecorder taskHistoryRecorder;

    @Override
    public void copyFromPlan(Long nodeMeasureId) {
        String regId = ContextInfoUtil.getContextUser().id();
        LocalDateTime now = AppClock.nowDateTime();
        NodeMeasure measure = nodeMeasureQueryPort.findById(nodeMeasureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND, "id: " + nodeMeasureId));

        List<MeasureTaskPlan> plans = measureTaskPlanQueryPort.findActiveByNodeMeasureId(nodeMeasureId);
        log.info("[plan-to-impl] TASK copyFromPlan start measureId={} regId={} activePlanRowCount={}", nodeMeasureId, regId,
                plans.size());

        List<MeasureTask> activeBefore = measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId);
        Map<Integer, MeasureTask> oldByTrackingId = MeasureTaskSnapshotUtil.mapByTrackingId(activeBefore);
        log.info(
                "[measure-capture] TASK BEFORE source=planToImpl measureId={} requesterId={} dbActiveCount={} snapshotMapSize={} trackingIds={}",
                nodeMeasureId,
                regId,
                activeBefore.size(),
                oldByTrackingId.size(),
                sortedTrackingKeyString(oldByTrackingId.keySet().stream()));

        for (MeasureTaskPlan plan : plans) {
            MeasureTask task = toTask(plan, regId, now);
            measureTaskCommandPort.save(task);
        }

        List<MeasureTask> activeAfter = measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId);
        Map<Integer, MeasureTask> newByTrackingId = MeasureTaskSnapshotUtil.mapByTrackingId(activeAfter);
        TaskUpdateSnapshotResult snapshots = TaskUpdateSnapshotResult.builder()
                .measureId(nodeMeasureId)
                .oldTaskByTrackingId(oldByTrackingId)
                .newTaskByTrackingId(newByTrackingId)
                .build();
        log.info(
                "[measure-capture] TASK AFTER source=planToImpl measureId={} requesterId={} dbActiveCount={} snapshotMapSize={} trackingIds={} hasSnapshotDiff={}",
                nodeMeasureId,
                regId,
                activeAfter.size(),
                newByTrackingId.size(),
                sortedTrackingKeyString(newByTrackingId.keySet().stream()),
                snapshots.hasTaskChanges());

        taskHistoryRecorder.recordHistory(snapshots, measure, regId, now);
        log.info("[plan-to-impl] TASK copyFromPlan done measureId={}", nodeMeasureId);
    }

    private static String sortedTrackingKeyString(Stream<Integer> keys) {
        return keys.filter(Objects::nonNull).sorted().map(String::valueOf).collect(Collectors.joining(",", "[", "]"));
    }

    private static MeasureTask toTask(MeasureTaskPlan plan, String regId, LocalDateTime now) {
        MeasureTask t = new MeasureTask();
        t.setNodeMeasureId(plan.getNodeMeasureId());
        t.setAction(plan.getAction());
        t.setTaskStatusCode(NOT_STARTED.getCode()); //TODO : not started 변경
        t.setStartDate(plan.getStartDate());
        t.setEndDate(plan.getEndDate());
        t.setPlanStartDate(plan.getStartDate());
        t.setPlanEndDate(plan.getEndDate());
        t.setDiffEndDay(0);
        t.setTrackingId(plan.getTrackingId());
        t.setIsActive(plan.getIsActive());
        t.setRegId(regId);
        t.setRegDtm(now);
        t.setUpdId(regId);
        t.setUpdDtm(now);
        return t;
    }
}
