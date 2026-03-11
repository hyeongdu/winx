package com.lge.winx.biz.lookup.application.port;

/** Measure Type 사업별 활성 여부 수정 UseCase. */
public interface MeasureTypeBusinessUpdateUseCase {

    void updateMeasureTypeBusiness(String code, Long nodeBusinessId, Boolean isActive);
}
