package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.nodemeasure.api.dto.response.ExecutionSectionResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureExecutionUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class NodeMeasureExecutionService implements NodeMeasureExecutionUseCase {

    @Override
    public ExecutionSectionResponse getExecution(Long id, String lang) {
        return new ExecutionSectionResponse();
    }
}
