package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.response.NodeMeasureYearRangeResponse;

public interface NodeMeasureYearRangeUseCase {
    NodeMeasureYearRangeResponse getYearRange(Long businessId);
}

