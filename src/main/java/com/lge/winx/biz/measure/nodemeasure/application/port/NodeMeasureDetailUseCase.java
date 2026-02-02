package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.NodeMeasureListResponse;

public interface NodeMeasureDetailUseCase {
    NodeMeasureListResponse getMeasure(Long id);
}
