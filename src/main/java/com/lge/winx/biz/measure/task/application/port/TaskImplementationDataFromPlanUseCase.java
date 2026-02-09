package com.lge.winx.biz.measure.task.application.port;

/**
 * 01→02 PLAN 승인 완료 시 measure_task_plan → measure_task → measure_task_history (version 0) 복사.
 * measure edit 등에서 재사용.
 */
public interface TaskImplementationDataFromPlanUseCase {

    void copyFromPlan(Long nodeMeasureId);
}
