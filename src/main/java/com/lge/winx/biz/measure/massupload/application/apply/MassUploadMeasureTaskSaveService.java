package com.lge.winx.biz.measure.massupload.application.apply;

import com.lge.winx.biz.measure.nodemeasure.application.component.NodeMeasureTaskHistoryRecorder;
import com.lge.winx.biz.measure.nodemeasure.application.dto.TaskUpdateSnapshotResult;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTaskPlan;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskPlanQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.measure.task.application.dto.TaskPlanSaveCommand;
import com.lge.winx.biz.measure.task.application.port.MeasureTaskPlanCommandPort;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import static com.lge.winx.common.constants.SystemConstant.SYSTEM_ID;

/**
 * Mass Upload 전용 — 시트에 나온 Task 행만 신규 등록·갱신한다.
 * 시트에 없는 기존 Task는 비활성화하지 않는다(API 일괄 저장의 full-replace 패턴과 구분).
 * <p>IL1·IL2 Plan과 동일한 텍스트가 {@code measure_task_plan.action}(과제명)에도 반영되도록 동기화한다.</p>
 * <p>저장 완료 후 {@link NodeMeasureTaskHistoryRecorder}로 전체 활성 task를 한 번에 전량 캡처한다.</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MassUploadMeasureTaskSaveService {

    private final MeasureTaskQueryPort measureTaskQueryPort;
    private final MeasureTaskCommandPort measureTaskCommandPort;
    private final MeasureTaskPlanQueryPort measureTaskPlanQueryPort;
    private final MeasureTaskPlanCommandPort measureTaskPlanCommandPort;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final NodeMeasureTaskHistoryRecorder taskHistoryRecorder;

    /**
     * Task 시트 Plan 열만 반영 — IL1 전체 또는 IL2에서 Implementation 단계 전 선행.
     * {@code plan_start_date}/{@code plan_end_date} 만 갱신하고, 기존 행의 실행일은 건드리지 않는다(신규 행은 null).
     */
    public void savePlanColumnsTasks(Long nodeMeasureId, List<MassUploadTaskSheetParsedRow> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        String userId = resolveUserId();
        LocalDateTime now = AppClock.nowDateTime();
        NodeMeasure measure = nodeMeasureQueryPort.findById(nodeMeasureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND, "id: " + nodeMeasureId));
        Map<Integer, MeasureTaskPlan> planByTracking = indexTaskPlansByTrackingId(nodeMeasureId);

        // before 스냅샷
        Map<Integer, MeasureTask> oldByTrackingId = toTrackingIdMap(
                measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId));

        for (MassUploadTaskSheetParsedRow r : rows) {
            validateTaskRowDateOrder(r);
            Optional<MeasureTask> existingOpt = measureTaskQueryPort.findActiveByNodeMeasureIdAndTrackingId(nodeMeasureId, r.trackingId());
            MeasureTask task = existingOpt.orElseGet(() -> newTaskShell(nodeMeasureId, r.trackingId(), userId, now));
            applyCommonFields(task, r, userId, now);
            task.setPlanStartDate(r.planStart());
            task.setPlanEndDate(r.planEnd());
            if (task.getId() == null) {
                task.setStartDate(null);
                task.setEndDate(null);
                task.setDiffEndDay(null);
            }
            measureTaskCommandPort.save(task);
            upsertMeasureTaskPlan(nodeMeasureId, r, planByTracking, userId);
        }

        // after 스냅샷 → 전체 전량 캡처
        Map<Integer, MeasureTask> newByTrackingId = toTrackingIdMap(
                measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId));
        taskHistoryRecorder.recordHistory(
                TaskUpdateSnapshotResult.builder()
                        .measureId(nodeMeasureId)
                        .oldTaskByTrackingId(oldByTrackingId)
                        .newTaskByTrackingId(newByTrackingId)
                        .build(),
                measure, userId, now);

        log.info("[MassUpload] measure tasks saved (Plan columns) | nodeMeasureId={} rowCount={}", nodeMeasureId, rows.size());
    }

    /**
     * IL2 두 번째 단계 — Act/FC 열을 {@code start_date}/{@code end_date}/{@code diff_end_day} 에 반영.
     * <p>Plan 일자는 기존 행에 이미 있으면 유지하고, 없을 때만 같은 IL2 시트 행의 Plan 시작/종료로 채운 뒤
     * {@link com.lge.winx.biz.measure.nodemeasure.application.TaskExecutionSaveService} 와 같이
     * {@code diff_end_day = Act/FC 종료 − Plan 종료} 일수를 넣는다.</p>
     */
    public void saveImplementationColumnsTasks(Long nodeMeasureId, List<MassUploadTaskSheetParsedRow> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        String userId = resolveUserId();
        LocalDateTime now = AppClock.nowDateTime();
        NodeMeasure measure = nodeMeasureQueryPort.findById(nodeMeasureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND, "id: " + nodeMeasureId));
        Map<Integer, MeasureTaskPlan> planByTracking = indexTaskPlansByTrackingId(nodeMeasureId);

        // before 스냅샷
        Map<Integer, MeasureTask> oldByTrackingId = toTrackingIdMap(
                measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId));

        for (MassUploadTaskSheetParsedRow r : rows) {
            validateTaskRowDateOrder(r);
            Optional<MeasureTask> existingOpt = measureTaskQueryPort.findActiveByNodeMeasureIdAndTrackingId(nodeMeasureId, r.trackingId());
            MeasureTask task = existingOpt.orElseGet(() -> newTaskShell(nodeMeasureId, r.trackingId(), userId, now));
            applyCommonFields(task, r, userId, now);
            if (task.getPlanStartDate() == null && r.planStart() != null) {
                task.setPlanStartDate(r.planStart());
            }
            if (task.getPlanEndDate() == null && r.planEnd() != null) {
                task.setPlanEndDate(r.planEnd());
            }
            task.setStartDate(r.implementationStart());
            task.setEndDate(r.implementationEnd());
            task.setDiffEndDay(calcDiffEndDay(task.getPlanEndDate(), task.getEndDate()));
            measureTaskCommandPort.save(task);
            upsertMeasureTaskPlan(nodeMeasureId, r, planByTracking, userId);
        }

        // after 스냅샷 → 전체 전량 캡처
        Map<Integer, MeasureTask> newByTrackingId = toTrackingIdMap(
                measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId));
        taskHistoryRecorder.recordHistory(
                TaskUpdateSnapshotResult.builder()
                        .measureId(nodeMeasureId)
                        .oldTaskByTrackingId(oldByTrackingId)
                        .newTaskByTrackingId(newByTrackingId)
                        .build(),
                measure, userId, now);

        log.info("[MassUpload] measure tasks saved (Implementation columns) | nodeMeasureId={} rowCount={}", nodeMeasureId, rows.size());
    }

    private static void applyCommonFields(MeasureTask task, MassUploadTaskSheetParsedRow r, String userId, LocalDateTime now) {
        task.setAction(r.action());
        task.setRemarks(r.remarks());
        task.setTaskStatusCode(r.taskStatusCode());
        if (task.getId() == null) {
            task.setRegId(userId);
            task.setRegDtm(now);
        }
        task.setUpdId(userId);
        task.setUpdDtm(now);
    }

    private static MeasureTask newTaskShell(Long nodeMeasureId, Integer trackingId, String userId, LocalDateTime now) {
        MeasureTask task = new MeasureTask();
        task.setNodeMeasureId(nodeMeasureId);
        task.setIsActive(true);
        task.setTrackingId(trackingId);
        task.setRegId(userId);
        task.setRegDtm(now);
        return task;
    }

    /**
     * 시트에서 파싱한 구간만 검사. 둘 다 있을 때 종료가 시작보다 이전이면 오류.
     */
    private static void validateTaskRowDateOrder(MassUploadTaskSheetParsedRow r) {
        Integer tid = r.trackingId();
        if (r.planStart() != null && r.planEnd() != null && r.planEnd().isBefore(r.planStart())) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST,
                    "Task trackingId=" + tid + ": Plan 종료일이 Plan 시작일보다 이전입니다.");
        }
        if (r.implementationStart() != null && r.implementationEnd() != null
                && r.implementationEnd().isBefore(r.implementationStart())) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST,
                    "Task trackingId=" + tid + ": Act/FC 종료일이 Act/FC 시작일보다 이전입니다.");
        }
    }

    private static Integer calcDiffEndDay(LocalDate planEndDate, LocalDate implementationEndDate) {
        if (implementationEndDate != null && planEndDate != null) {
            return (int) ChronoUnit.DAYS.between(planEndDate, implementationEndDate);
        }
        return null;
    }

    private static String resolveUserId() {
        String u = ContextInfoUtil.getContextMemberNoToString();
        return (u != null && !u.isBlank()) ? u : SYSTEM_ID;
    }

    private Map<Integer, MeasureTask> toTrackingIdMap(List<MeasureTask> tasks) {
        Map<Integer, MeasureTask> map = new LinkedHashMap<>();
        for (MeasureTask t : tasks) {
            if (t.getTrackingId() != null) {
                map.put(t.getTrackingId(), t);
            }
        }
        return map;
    }

    /**
     * {@code measure_task}와 동일한 Action Plan·Plan 일자를 {@code measure_task_plan}에 맞춘다.
     * (웹 IL1 임시저장은 plan 테이블 기준이므로 Mass Upload도 동일 스냅샷이 필요하다.)
     */
    private void upsertMeasureTaskPlan(Long nodeMeasureId, MassUploadTaskSheetParsedRow r,
                                       Map<Integer, MeasureTaskPlan> planByTracking, String userId) {
        TaskPlanSaveCommand cmd = new TaskPlanSaveCommand();
        cmd.setName(r.action());
        cmd.setStartDate(r.planStart());
        cmd.setEndDate(r.planEnd());
        cmd.setTrackingId(r.trackingId());
        MeasureTaskPlan existing = planByTracking.get(r.trackingId());
        if (existing != null) {
            cmd.setTaskStatusCode(existing.getTaskStatusCode());
            measureTaskPlanCommandPort.updatePlan(existing.getId(), cmd, userId);
        } else {
            cmd.setTaskStatusCode(null);
            measureTaskPlanCommandPort.insertPlan(nodeMeasureId, cmd, userId);
        }
    }

    private Map<Integer, MeasureTaskPlan> indexTaskPlansByTrackingId(Long nodeMeasureId) {
        List<MeasureTaskPlan> plans = measureTaskPlanQueryPort.findByNodeMeasureId(nodeMeasureId);
        return plans.stream()
                .filter(p -> p.getTrackingId() != null)
                .collect(Collectors.toMap(MeasureTaskPlan::getTrackingId, p -> p, (a, b) -> a));
    }
}
