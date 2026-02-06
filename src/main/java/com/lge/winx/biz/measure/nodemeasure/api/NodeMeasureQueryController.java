package com.lge.winx.biz.measure.nodemeasure.api;

import com.lge.winx.biz.measure.nodemeasure.api.dto.NodeMeasureListRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.NodeMeasureListResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.NodeMeasureDetailResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureDetailUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureListUseCase;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/v2/measure/node-measures")
@RequiredArgsConstructor
public class NodeMeasureQueryController {

    private final NodeMeasureListUseCase nodeMeasureListUseCase;
    private final NodeMeasureDetailUseCase nodeMeasureDetailUseCase;

    @GetMapping
    @Operation(summary = "Measure List 조회", description = "")
    public Page<NodeMeasureListResponse> getMeasures(@ModelAttribute NodeMeasureListRequest request) {
        return nodeMeasureListUseCase.getMeasures(request);
    }

    @GetMapping("/track/{trackingId}")
    @Operation(summary = "Measure 상세조회 (trackingId)", description = "")
    public NodeMeasureDetailResponse getMeasure(@PathVariable String trackingId) {
        return nodeMeasureDetailUseCase.getMeasure(trackingId);
    }

}
