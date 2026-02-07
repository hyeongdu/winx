package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.response.SpecificationSectionResponse;

public interface NodeMeasureSpecificationUseCase {
    SpecificationSectionResponse getSpecification(Long id, String lang);
}
