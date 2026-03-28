package com.lge.winx.biz.measure.task.application;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTaskHistory;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTaskPlan;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskHistoryCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskPlanQueryPort;
import com.lge.winx.biz.measure.task.application.port.TaskImplementationDataFromPlanUseCase;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.lge.winx.common.enums.ComTaskStatusCode.NOT_STARTED;
import static com.lge.winx.common.enums.ComTaskStatusCode.STARTED;

/**
 * 01→02 PLAN 승인 완료 시 task_plan → task → task_history (version 0). measure edit 등에서 재사용.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class TaskImplementationDataFromPlanService implements TaskImplementationDataFromPlanUseCase {

    private static final int VERSION_ZERO = 0;

    private final MeasureTaskPlanQueryPort measureTaskPlanQueryPort;
    private final MeasureTaskCommandPort measureTaskCommandPort;
    private final MeasureTaskHistoryCommandPort measureTaskHistoryCommandPort;

    @Override
    public void copyFromPlan(Long nodeMeasureId) {
        String regId = ContextInfoUtil.getContextUser().id();
        LocalDateTime now = AppClock.nowDateTime();
        List<MeasureTaskPlan> plans = measureTaskPlanQueryPort.findActiveByNodeMeasureId(nodeMeasureId);

        for (MeasureTaskPlan plan : plans) {
            MeasureTask task = toTask(plan, regId, now);
            task = measureTaskCommandPort.save(task);

            MeasureTaskHistory history = toTaskHistory(task, regId, now);
            measureTaskHistoryCommandPort.save(history);
        }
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
        t.setDiffEndDay(0); // version 0 초기 스냅샷
        t.setTrackingId(plan.getTrackingId());
        t.setIsActive(plan.getIsActive());
        t.setRegId(regId);
        t.setRegDtm(now);
        t.setUpdId(regId);
        t.setUpdDtm(now);
        return t;
    }

    private static MeasureTaskHistory toTaskHistory(MeasureTask task, String regId, LocalDateTime now) {
        MeasureTaskHistory h = new MeasureTaskHistory();
        h.setMeasureTaskId(task.getId());
        h.setNodeMeasureId(task.getNodeMeasureId());
        h.setAction(task.getAction());
        h.setTaskStatusCode(task.getTaskStatusCode());
        h.setPlanStartDate(task.getPlanStartDate());
        h.setPlanEndDate(task.getPlanEndDate());
        h.setStartDate(task.getStartDate());
        h.setEndDate(task.getEndDate());
        h.setDiffEndDay(0); // version 0은 초기 스냅샷이므로 0
        h.setRemarks(task.getRemarks());
        h.setTrackingId(task.getTrackingId());
        h.setVersion(VERSION_ZERO);
        h.setIsChanged(Boolean.FALSE);
        // TODO: remove legacy task_change_type_code dependent flow completely.
        // h.setTaskChangeTypeCode(ComTaskChangeTypeCode.INITIAL_REGISTRATION.getCode());
        h.setIsChangedAction(Boolean.FALSE);
        h.setIsChangedTaskStatusCode(Boolean.FALSE);
        h.setIsChangedStartDate(Boolean.FALSE);
        h.setIsChangedEndDate(Boolean.FALSE);
        h.setIsChangedDiffEndDay(Boolean.FALSE);
        h.setIsChangedRemarks(Boolean.FALSE);
        h.setIsChangedPlanStartDate(Boolean.FALSE);
        h.setIsChangedPlanEndDate(Boolean.FALSE);
        h.setRegId(regId);
        h.setRegDtm(now);
        return h;
    }
}
