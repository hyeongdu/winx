package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveRealizationRequest;

public interface NodeMeasureRealizationSaveUseCase {
    void saveRealization(SaveRealizationRequest request);
}
