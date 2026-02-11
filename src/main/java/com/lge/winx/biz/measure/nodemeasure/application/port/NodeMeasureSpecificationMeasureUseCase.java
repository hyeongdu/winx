package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.response.SpecificationMeasureResponse;

public interface NodeMeasureSpecificationMeasureUseCase {
    SpecificationMeasureResponse getSpecificationMeasure(Long id, String lang);
}
