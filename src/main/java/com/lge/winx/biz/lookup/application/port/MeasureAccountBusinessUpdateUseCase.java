package com.lge.winx.biz.lookup.application.port;

/** Measure Account 사업별 활성 여부 수정 UseCase. */
public interface MeasureAccountBusinessUpdateUseCase {

    void updateMeasureAccountBusiness(String code, Long nodeBusinessId, Boolean isActive);
}
