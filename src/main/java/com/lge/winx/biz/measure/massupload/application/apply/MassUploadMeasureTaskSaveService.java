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
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import static com.lge.winx.common.constants.SystemConstant.SYSTEM_ID;

/**
 * Mass Upload 전용 — 시트에 나온 Task 행만 신규 등록·갱신한다.
 * 시트에 없는 기존 Task는 비활성화하지 않는다(API 일괄 저장의 full-replace 패턴과 구분).
 * <p>IL1: {@link #savePlanTableOnly} — {@code measure_task_plan}만 저장, history 없음.</p>
 * <p>IL2 plan 단계: {@link #savePlanColumnsTasks} — {@code measure_task_plan} + {@code measure_task}(plan 컬럼) + history.</p>
 * <p>IL2 implementation 단계: {@link #saveImplementationColumnsTasks} — {@code measure_task}(impl 컬럼) + history.</p>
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
     * IL1 전용 — {@code measure_task_plan}만 갱신한다. {@code measure_task}는 건드리지 않는다.
     */
    public void savePlanTableOnly(Long nodeMeasureId, List<MassUploadTaskSheetParsedRow> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        String userId = resolveUserId();
        Map<Integer, MeasureTaskPlan> planByTracking = indexTaskPlansByTrackingId(nodeMeasureId);

        for (MassUploadTaskSheetParsedRow r : rows) {
            validateTaskRowDateOrder(r);
            upsertMeasureTaskPlan(nodeMeasureId, r, planByTracking, userId);
        }

        log.info("[MassUpload] measure task plan table saved (IL1, plan only) | nodeMeasureId={} rowCount={}", nodeMeasureId, rows.size());
    }

    /**
     * IL2 plan 단계 — {@code plan_start_date}/{@code plan_end_date}를 {@code measure_task}에 반영하고
     * {@code measure_task_plan}도 동기화한다. 변경 이력을 {@code measure_task_history}에 기록한다.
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

        Map<Integer, MeasureTask> oldByTrackingId = toSnapshotMap(
                measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId));

        for (MassUploadTaskSheetParsedRow r : rows) {
            validateTaskRowDateOrder(r);
            Optional<MeasureTask> existingOpt = measureTaskQueryPort.findActiveByNodeMeasureIdAndTrackingId(nodeMeasureId, r.trackingId());
            MeasureTask task = existingOpt.orElseGet(() -> newTaskShell(nodeMeasureId, r.trackingId(), userId, now));
            applyCommonFields(task, r, userId, now);
            task.setPlanStartDate(r.planStart());
            task.setPlanEndDate(r.planEnd());
            if (task.getId() == null) {
                task.setStartDate(r.planStart());
                task.setEndDate(r.planEnd());
                task.setDiffEndDay(0);
            }
            measureTaskCommandPort.save(task);
            upsertMeasureTaskPlan(nodeMeasureId, r, planByTracking, userId);
        }

        Map<Integer, MeasureTask> newByTrackingId = toTrackingIdMap(
                measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId));
        if (isAnyTaskChanged(oldByTrackingId, newByTrackingId)) {
            taskHistoryRecorder.recordHistory(
                    TaskUpdateSnapshotResult.builder()
                            .measureId(nodeMeasureId)
                            .oldTaskByTrackingId(oldByTrackingId)
                            .newTaskByTrackingId(newByTrackingId)
                            .build(),
                    measure, userId, now);
        }

        log.info("[MassUpload] measure task plan columns saved (IL2 plan step) | nodeMeasureId={} rowCount={}", nodeMeasureId, rows.size());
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

        // before 스냅샷 — entity 참조가 아닌 값 복사본으로 저장 (JPA 1차 캐시로 인한 오염 방지)
        Map<Integer, MeasureTask> oldByTrackingId = toSnapshotMap(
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
            if (r.implementationStart() != null) {
                task.setStartDate(r.implementationStart());
            }
            if (r.implementationEnd() != null) {
                task.setEndDate(r.implementationEnd());
            }
            task.setDiffEndDay(calcDiffEndDay(task.getPlanEndDate(), task.getEndDate()));
            measureTaskCommandPort.save(task);
            upsertMeasureTaskPlan(nodeMeasureId, r, planByTracking, userId);
        }

        // after 스냅샷 → 하나라도 변경된 task가 있을 때만 전량 캡처
        Map<Integer, MeasureTask> newByTrackingId = toTrackingIdMap(
                measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId));
        if (isAnyTaskChanged(oldByTrackingId, newByTrackingId)) {
            taskHistoryRecorder.recordHistory(
                    TaskUpdateSnapshotResult.builder()
                            .measureId(nodeMeasureId)
                            .oldTaskByTrackingId(oldByTrackingId)
                            .newTaskByTrackingId(newByTrackingId)
                            .build(),
                    measure, userId, now);
        }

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

    private static boolean isAnyTaskChanged(Map<Integer, MeasureTask> oldMap, Map<Integer, MeasureTask> newMap) {
        for (Map.Entry<Integer, MeasureTask> e : newMap.entrySet()) {
            MeasureTask newTask = e.getValue();
            MeasureTask oldTask = oldMap.get(e.getKey());
            if (oldTask == null) {
                return true;
            }
            if (!Objects.equals(oldTask.getStartDate(), newTask.getStartDate())
                    || !Objects.equals(oldTask.getEndDate(), newTask.getEndDate())
                    || !Objects.equals(oldTask.getDiffEndDay(), newTask.getDiffEndDay())
                    || !Objects.equals(oldTask.getPlanStartDate(), newTask.getPlanStartDate())
                    || !Objects.equals(oldTask.getPlanEndDate(), newTask.getPlanEndDate())
                    || !Objects.equals(oldTask.getAction(), newTask.getAction())
                    || !Objects.equals(oldTask.getRemarks(), newTask.getRemarks())
                    || !Objects.equals(oldTask.getTaskStatusCode(), newTask.getTaskStatusCode())) {
                return true;
            }
        }
        return false;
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

    /**
     * entity 참조 대신 비교에 필요한 필드값만 복사한 새 객체로 맵을 만든다.
     * JPA 1차 캐시로 인해 entity를 직접 참조하면, 이후 수정 시 before 스냅샷도 같이 변경되어
     * isAnyTaskChanged 가 항상 false를 반환하는 문제를 방지한다.
     */
    private Map<Integer, MeasureTask> toSnapshotMap(List<MeasureTask> tasks) {
        Map<Integer, MeasureTask> map = new LinkedHashMap<>();
        for (MeasureTask t : tasks) {
            if (t.getTrackingId() != null) {
                map.put(t.getTrackingId(), snapshotTask(t));
            }
        }
        return map;
    }

    private static MeasureTask snapshotTask(MeasureTask t) {
        MeasureTask s = new MeasureTask();
        s.setTrackingId(t.getTrackingId());
        s.setAction(t.getAction());
        s.setRemarks(t.getRemarks());
        s.setTaskStatusCode(t.getTaskStatusCode());
        s.setPlanStartDate(t.getPlanStartDate());
        s.setPlanEndDate(t.getPlanEndDate());
        s.setStartDate(t.getStartDate());
        s.setEndDate(t.getEndDate());
        s.setDiffEndDay(t.getDiffEndDay());
        return s;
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
