package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.nodemeasure.api.dto.response.RealizationSectionResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureRealizationUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class NodeMeasureRealizationService implements NodeMeasureRealizationUseCase {

    @Override
    public RealizationSectionResponse getRealization(Long id, String lang) {
        return new RealizationSectionResponse();
    }
}
