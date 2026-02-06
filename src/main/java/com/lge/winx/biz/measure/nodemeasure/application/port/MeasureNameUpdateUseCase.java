package com.lge.winx.biz.measure.nodemeasure.application.port;

public interface MeasureNameUpdateUseCase {
    void updateName(Long businessId, Long measureId, String name);
}
