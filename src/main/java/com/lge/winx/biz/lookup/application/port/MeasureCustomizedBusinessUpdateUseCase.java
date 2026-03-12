package com.lge.winx.biz.lookup.application.port;

/** Measure Customized 사업별 활성 여부 수정 UseCase. */
public interface MeasureCustomizedBusinessUpdateUseCase {

    void updateMeasureCustomizedBusiness(String code, Long nodeBusinessId, Boolean isActive);
}
