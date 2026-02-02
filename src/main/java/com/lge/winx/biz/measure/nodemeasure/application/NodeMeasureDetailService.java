package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.nodemeasure.api.dto.NodeMeasureListResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureDetailUseCase;
import org.springframework.stereotype.Service;


@Service
public class NodeMeasureDetailService implements NodeMeasureDetailUseCase {

    @Override
    public NodeMeasureListResponse getMeasure(Long id) {
        return null;
    }
}
