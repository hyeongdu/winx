package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.response.NodeMeasureDetailResponse;

public interface NodeMeasureDetailUseCase {
    NodeMeasureDetailResponse getMeasure(Long id, String lang);
}
