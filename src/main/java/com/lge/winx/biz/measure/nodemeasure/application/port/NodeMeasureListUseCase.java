package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.NodeMeasureListRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.NodeMeasureListResponse;
import org.springframework.data.domain.Page;

public interface NodeMeasureListUseCase {
    Page<NodeMeasureListResponse> getMeasures(NodeMeasureListRequest request);
}
