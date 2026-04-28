package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.response.PotentialExecutionSectionResponse;

public interface PotentialExecutionQueryUseCase {
    PotentialExecutionSectionResponse getPotentials(Long nodeMeasureId, String lang);
}
