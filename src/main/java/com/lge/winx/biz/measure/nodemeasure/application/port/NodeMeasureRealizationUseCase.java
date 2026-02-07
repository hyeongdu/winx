package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.response.RealizationSectionResponse;

public interface NodeMeasureRealizationUseCase {
    RealizationSectionResponse getRealization(Long id, String lang);
}
