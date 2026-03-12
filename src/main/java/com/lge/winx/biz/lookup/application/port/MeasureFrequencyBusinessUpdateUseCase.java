package com.lge.winx.biz.lookup.application.port;

/** Measure Frequency 사업별 활성 여부 수정 UseCase. */
public interface MeasureFrequencyBusinessUpdateUseCase {

    void updateMeasureFrequencyBusiness(String code, Long nodeBusinessId, Boolean isActive);
}
