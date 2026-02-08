package com.lge.winx.biz.measure.potential.application.port;

/**
 * 01→02 PLAN 승인 완료 시 measure_potential_plan → measure_potential → measure_potential_history (version 0),
 * measure_potential_plan_detail → measure_potential_detail → measure_potential_detail_history (version 0) 복사.
 * measure edit 등에서 재사용.
 */
public interface PotentialImplementationDataFromPlanUseCase {

    void copyFromPlan(Long nodeMeasureId);
}
