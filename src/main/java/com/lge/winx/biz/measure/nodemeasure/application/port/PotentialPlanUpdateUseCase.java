package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.application.dto.PotentialPlanUpdateCommand;

/**
 * POTENTIAL - UPDATE[ACT/FC] 연동 UseCase.
 * measureId·from/to 통화·수정·추가 건 Map을 한 번에 받아 연동 처리.
 */
public interface PotentialPlanUpdateUseCase {

    void updatePotentialPlan(PotentialPlanUpdateCommand command);
}
